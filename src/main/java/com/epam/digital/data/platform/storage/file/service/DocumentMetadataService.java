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
import com.epam.digital.data.platform.storage.file.repository.DocumentMetadataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(prefix = "data-platform.datasource", name = "url")
public class DocumentMetadataService {

  private final DocumentMetadataRepository documentMetadataRepository;

  public void save(String applicationId, String documentId, Map<String, String> metadata) {
    log.debug("Saving document metadata with id {} for application with id {}", documentId, applicationId);
    documentMetadataRepository.save(
      DocumentMetadata.builder()
          .applicationId(applicationId)
          .documentId(documentId)
          .documentMetadata(metadata)
          .createdAt(LocalDateTime.now(ZoneOffset.UTC))
          .build()
    );
    log.debug("Document metadata with id {} for application with id {} was saved successfully", documentId, applicationId);
  }

  public List<String> findDocumentIdByApplicationId(String applicationId) {
    log.debug("Finding document ids for application with id {}", applicationId);
    var documentIds = documentMetadataRepository.findDocumentIdByApplicationId(applicationId);
    log.debug("Found document ids {} for application with id {}", documentIds, applicationId);
    return documentIds;
  }

  public Optional<DocumentMetadata> findByDocumentId(String documentId) {
    log.debug("Finding document by document id {}", documentId);
    var document = documentMetadataRepository.findByDocumentId(documentId);
    log.debug("Found document for document id {}: {}", documentId, document.isPresent());
    return document;
  }

  public List<DocumentMetadata> findByDocumentIds(Collection<String> documentIds) {
    log.debug("Finding documents by document ids {}", documentIds);
    var documents = documentMetadataRepository.findByDocumentIdIn(documentIds);
    log.debug("Found {} documents for document ids {}", documents.size(), documentIds);
    return documents;
  }

  public List<DocumentMetadata> findDocumentMetadataOlderThanTtl(long ttl) {
    log.debug("Finding document ids of documents created before {} days", ttl);
    var localDateTime = LocalDateTime.now().minusDays(ttl).atZone(ZoneOffset.UTC).toLocalDateTime();
    var documentMetadata = documentMetadataRepository.findByCreatedAtBefore(localDateTime);
    log.debug("Found {} document ids of documents created before {} days", documentMetadata.size(), ttl);
    return documentMetadata;
  }

  public void deleteByApplicationIds(Set<String> applicationIds) {
    log.debug("Deleting document metadata for applications with ids {}", applicationIds);
    documentMetadataRepository.deleteByApplicationIdIn(applicationIds);
    log.debug("Document metadata for applications with ids {} was deleted successfully", applicationIds);
  }

  public long deleteByDocumentIds(Collection<String> documentIds) {
    log.debug("Deleting document metadata for documents with ids {}", documentIds);
    var deletedCount = documentMetadataRepository.deleteByDocumentIdIn(documentIds);
    log.debug("Deleted {} document metadata records for documents with ids {}", deletedCount, documentIds);
    return deletedCount;
  }
}
