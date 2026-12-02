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
import net.bytebuddy.utility.RandomString;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DocumentCleanerScheduledJobTest {

  @InjectMocks
  private DocumentCleanerScheduledJob documentCleanerScheduledJob;

  @Mock
  private FormDataFileStorageService formDataFileStorageService;

  @Mock
  private DocumentMetadataService documentMetadataService;

  @Mock
  private DistributedLockService distributedLockService;

  private final long ttl = 30L;
  private final int batchSize = 3;

  @BeforeEach
  void init() {
    ReflectionTestUtils.setField(documentCleanerScheduledJob, "ttl", ttl);
    ReflectionTestUtils.setField(documentCleanerScheduledJob, "batchSize", batchSize);

    // By default, allow lock acquisition
    when(distributedLockService.tryAcquireLock(anyString())).thenReturn(true);
  }

  @Test
  void testDocumentDataCleanHappyPathWithBatches() {
    // Given: 7 documents to be cleaned, split into 3 batches (3, 3, 1)
    var applicationId1 = RandomString.make();
    var applicationId2 = RandomString.make();
    var applicationId3 = RandomString.make();
    var documentId1 = RandomString.make();
    var documentId2 = RandomString.make();
    var documentId3 = RandomString.make();
    var documentId4 = RandomString.make();
    var documentId5 = RandomString.make();
    var documentId6 = RandomString.make();
    var documentId7 = RandomString.make();

    var document1 = DocumentMetadata.builder()
        .applicationId(applicationId1)
        .documentId(documentId1)
        .createdAt(LocalDateTime.now().minusDays(40))
        .build();

    var document2 = DocumentMetadata.builder()
        .applicationId(applicationId1)
        .documentId(documentId2)
        .createdAt(LocalDateTime.now().minusDays(35))
        .build();

    var document3 = DocumentMetadata.builder()
        .applicationId(applicationId2)
        .documentId(documentId3)
        .createdAt(LocalDateTime.now().minusDays(50))
        .build();

    var document4 = DocumentMetadata.builder()
        .applicationId(applicationId2)
        .documentId(documentId4)
        .createdAt(LocalDateTime.now().minusDays(45))
        .build();

    var document5 = DocumentMetadata.builder()
        .applicationId(applicationId3)
        .documentId(documentId5)
        .createdAt(LocalDateTime.now().minusDays(60))
        .build();

    var document6 = DocumentMetadata.builder()
        .applicationId(applicationId3)
        .documentId(documentId6)
        .createdAt(LocalDateTime.now().minusDays(55))
        .build();

    var document7 = DocumentMetadata.builder()
        .applicationId(applicationId1)
        .documentId(documentId7)
        .createdAt(LocalDateTime.now().minusDays(70))
        .build();

    var oldDocuments = List.of(document1, document2, document3, document4, document5, document6, document7);

    when(documentMetadataService.findDocumentMetadataOlderThanTtl(ttl))
        .thenReturn(oldDocuments);

    // When
    documentCleanerScheduledJob.documentDataClean();

    // Then: Verify all documents were deleted from storage
    verify(documentMetadataService).findDocumentMetadataOlderThanTtl(ttl);
    verify(formDataFileStorageService).delete(documentId1);
    verify(formDataFileStorageService).delete(documentId2);
    verify(formDataFileStorageService).delete(documentId3);
    verify(formDataFileStorageService).delete(documentId4);
    verify(formDataFileStorageService).delete(documentId5);
    verify(formDataFileStorageService).delete(documentId6);
    verify(formDataFileStorageService).delete(documentId7);

    // Verify DB deletions were called for each batch
    // Batch 1: documents 1, 2, 3 -> applicationIds 1, 2
    verify(documentMetadataService).deleteByDocumentIds(Set.of(documentId1, documentId2, documentId3));
    // Batch 2: documents 4, 5, 6 -> applicationIds 2, 3
    verify(documentMetadataService).deleteByDocumentIds(Set.of(documentId4, documentId5, documentId6));
    // Batch 3: document 7 -> applicationId 1
    verify(documentMetadataService).deleteByDocumentIds(Set.of(documentId7));
  }

  @Test
  void testDocumentDataCleanWithOldDocuments() {
    var applicationId1 = RandomString.make();
    var applicationId2 = RandomString.make();
    var documentId1 = RandomString.make();
    var documentId2 = RandomString.make();
    var documentId3 = RandomString.make();

    var document1 = DocumentMetadata.builder()
        .applicationId(applicationId1)
        .documentId(documentId1)
        .createdAt(LocalDateTime.now().minusDays(40))
        .build();

    var document2 = DocumentMetadata.builder()
        .applicationId(applicationId1)
        .documentId(documentId2)
        .createdAt(LocalDateTime.now().minusDays(35))
        .build();

    var document3 = DocumentMetadata.builder()
        .applicationId(applicationId2)
        .documentId(documentId3)
        .createdAt(LocalDateTime.now().minusDays(50))
        .build();

    var oldDocuments = List.of(document1, document2, document3);

    when(documentMetadataService.findDocumentMetadataOlderThanTtl(ttl))
        .thenReturn(oldDocuments);

    documentCleanerScheduledJob.documentDataClean();

    verify(distributedLockService).tryAcquireLock(anyString());
    verify(documentMetadataService).findDocumentMetadataOlderThanTtl(ttl);
    verify(formDataFileStorageService).delete(documentId1);
    verify(formDataFileStorageService).delete(documentId2);
    verify(formDataFileStorageService).delete(documentId3);
    verify(documentMetadataService).deleteByDocumentIds(Set.of(documentId1, documentId2, documentId3));
  }

  @Test
  void testDocumentDataCleanWithNoOldDocuments() {
    when(documentMetadataService.findDocumentMetadataOlderThanTtl(ttl))
        .thenReturn(Collections.emptyList());

    documentCleanerScheduledJob.documentDataClean();

    verify(distributedLockService).tryAcquireLock(anyString());
    verify(documentMetadataService).findDocumentMetadataOlderThanTtl(ttl);
    verify(formDataFileStorageService, never()).delete(any());
    verify(documentMetadataService, never()).deleteByApplicationIds(any());
  }

  @Test
  void testDocumentDataCleanWithSingleDocument() {
    var applicationId = RandomString.make();
    var documentId = RandomString.make();

    var document = DocumentMetadata.builder()
        .applicationId(applicationId)
        .documentId(documentId)
        .createdAt(LocalDateTime.now().minusDays(60))
        .build();

    when(documentMetadataService.findDocumentMetadataOlderThanTtl(ttl))
        .thenReturn(List.of(document));

    documentCleanerScheduledJob.documentDataClean();

    verify(distributedLockService).tryAcquireLock(anyString());
    verify(documentMetadataService).findDocumentMetadataOlderThanTtl(ttl);
    verify(formDataFileStorageService).delete(documentId);
    verify(documentMetadataService).deleteByDocumentIds(Set.of(documentId));
  }

  @Test
  void testDocumentDataClean_shouldNotExecute_whenLockCannotBeAcquired() {
    // Given
    when(distributedLockService.tryAcquireLock(anyString())).thenReturn(false);

    // When
    documentCleanerScheduledJob.documentDataClean();

    // Then
    verify(distributedLockService).tryAcquireLock(anyString());
    verify(documentMetadataService, never()).findDocumentMetadataOlderThanTtl(anyLong());
    verify(formDataFileStorageService, never()).delete(any());
    verify(documentMetadataService, never()).deleteByApplicationIds(any());
  }
}
