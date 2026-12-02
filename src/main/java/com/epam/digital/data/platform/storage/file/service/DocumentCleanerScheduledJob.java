/*
 * Copyright 2026 EPAM Systems.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.epam.digital.data.platform.storage.file.service;


import com.epam.digital.data.platform.storage.file.dto.DocumentMetadata;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Scheduled job for cleaning up old document data.
 * <p>
 * Uses distributed locking via PostgreSQL advisory locks to ensure the job
 * runs only once across multiple pod instances in a clustered environment.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(prefix = "document-metadata", name = "scheduled.enabled", havingValue = "true")
public class DocumentCleanerScheduledJob {

  private static final String LOCK_NAME = "document-cleaner-job";

  @Value("${document-metadata.ttl:30}")
  private long ttl;

  @Value("${document-metadata.scheduled.clean-documents.batch-size:100}")
  private int batchSize;

  private final FormDataFileStorageService formDataFileStorageService;
  private final DocumentMetadataService documentMetadataService;
  private final DistributedLockService distributedLockService;

  @Scheduled(cron = "${document-metadata.scheduled.clean-documents.cron}",
      zone = "${document-metadata.scheduled.clean-documents.timezone}")
  @Transactional
  public void documentDataClean() {
    log.info("Attempting to acquire lock for scheduled job: {}", LOCK_NAME);
    if (!distributedLockService.tryAcquireLock(LOCK_NAME)) {
      log.debug("Could not acquire lock for scheduled job: {}. Another instance is already running this job.",
          LOCK_NAME);
      return;
    }

    // Lock is automatically released when the transaction ends (commit or rollback)
    log.debug("Lock acquired. Starting scheduled job for cleaning document data older than {} days with " +
        "batch size {}", ttl, batchSize);
    var documentMetadataList = documentMetadataService.findDocumentMetadataOlderThanTtl(ttl);

    if (documentMetadataList.isEmpty()) {
      log.info("No document data older than {} days found for cleaning", ttl);
      return;
    }

    log.info("Found {} documents to clean", documentMetadataList.size());

    List<DocumentMetadata> batch = new ArrayList<>(batchSize);
    for (int i = 0; i < documentMetadataList.size(); i++) {
      batch.add(documentMetadataList.get(i));

      if (batch.size() == batchSize || i == documentMetadataList.size() - 1) {
        int batchNumber = (i / batchSize) + 1;
        processBatch(batch, batchNumber);
        batch.clear();
      }
    }
    log.info("Finished scheduled job for cleaning document data older than {} days", ttl);
  }

  protected void processBatch(List<DocumentMetadata> batch, int batchNumber) {
    log.debug("Processing batch {} with {} documents", batchNumber, batch.size());

    for (DocumentMetadata metadata : batch) {
      try {
        formDataFileStorageService.delete(metadata.getDocumentId());
      } catch (Exception e) {
        log.error("Failed to delete document {} from storage for application {}",
              metadata.getDocumentId(), metadata.getApplicationId(), e);
        batch.remove(metadata);
      }
    }

    Set<String> documentIdsToDelete = batch.stream()
        .map(DocumentMetadata::getDocumentId)
        .collect(Collectors.toSet());

    if (!documentIdsToDelete.isEmpty()) {
      try {
        documentMetadataService.deleteByDocumentIds(documentIdsToDelete);
        log.info("Batch {} completed: deleted {} application records from DB",
                 batchNumber, documentIdsToDelete.size());
      } catch (Exception e) {
        log.error("Failed to delete application records from DB for batch {}", batchNumber, e);
      }
    }
  }
}
