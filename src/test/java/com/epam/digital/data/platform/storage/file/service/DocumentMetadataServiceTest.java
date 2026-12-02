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
import net.bytebuddy.utility.RandomString;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DocumentMetadataServiceTest {

  @Mock
  private DocumentMetadataRepository documentMetadataRepository;

  private DocumentMetadataService service;

  @BeforeEach
  void init() {
    service = new DocumentMetadataService(documentMetadataRepository);
  }

  @Test
  void testSave() {
    var applicationId = RandomString.make();
    var documentId = RandomString.make();
    var metadata = Map.of("key1", "value1", "key2", "value2");

    service.save(applicationId, documentId, metadata);

    ArgumentCaptor<DocumentMetadata> captor = ArgumentCaptor.forClass(DocumentMetadata.class);
    verify(documentMetadataRepository).save(captor.capture());

    var savedDocument = captor.getValue();
    assertThat(savedDocument.getApplicationId()).isEqualTo(applicationId);
    assertThat(savedDocument.getDocumentId()).isEqualTo(documentId);
    assertThat(savedDocument.getDocumentMetadata()).isEqualTo(metadata);
    assertThat(savedDocument.getCreatedAt()).isNotNull();
  }

  @Test
  void testFindDocumentIdByApplicationId() {
    var applicationId = RandomString.make();
    var documentId1 = RandomString.make();
    var documentId2 = RandomString.make();
    var expectedDocumentIds = List.of(documentId1, documentId2);

    when(documentMetadataRepository.findDocumentIdByApplicationId(applicationId))
        .thenReturn(expectedDocumentIds);

    var result = service.findDocumentIdByApplicationId(applicationId);

    assertThat(result).isEqualTo(expectedDocumentIds);
    verify(documentMetadataRepository).findDocumentIdByApplicationId(applicationId);
  }

  @Test
  void testFindByDocumentId() {
    var documentId = RandomString.make();
    var applicationId = RandomString.make();
    var metadata = Map.of("key1", "value1", "key2", "value2");
    
    var expectedDocument = DocumentMetadata.builder()
        .applicationId(applicationId)
        .documentId(documentId)
        .documentMetadata(metadata)
        .createdAt(LocalDateTime.now())
        .build();

    when(documentMetadataRepository.findByDocumentId(documentId))
        .thenReturn(Optional.of(expectedDocument));

    var result = service.findByDocumentId(documentId);

    assertThat(result).isPresent();
    assertThat(result.get().getDocumentId()).isEqualTo(documentId);
    assertThat(result.get().getApplicationId()).isEqualTo(applicationId);
    assertThat(result.get().getDocumentMetadata()).isEqualTo(metadata);
    verify(documentMetadataRepository).findByDocumentId(documentId);
  }

  @Test
  void testFindByDocumentIdReturnsEmpty() {
    var documentId = RandomString.make();

    when(documentMetadataRepository.findByDocumentId(documentId))
        .thenReturn(Optional.empty());

    var result = service.findByDocumentId(documentId);

    assertThat(result).isEmpty();
    verify(documentMetadataRepository).findByDocumentId(documentId);
  }

  @Test
  void testFindApplicationIdsOlderThanTtl() {
    var ttl = 30L;
    var applicationId1 = RandomString.make();
    var applicationId2 = RandomString.make();
    var documentId1 = RandomString.make();
    var documentId2 = RandomString.make();
    
    var document1 = DocumentMetadata.builder()
        .applicationId(applicationId1)
        .documentId(documentId1)
        .createdAt(LocalDateTime.now().minusDays(40))
        .build();
    
    var document2 = DocumentMetadata.builder()
        .applicationId(applicationId2)
        .documentId(documentId2)
        .createdAt(LocalDateTime.now().minusDays(35))
        .build();
    
    var expectedDocuments = List.of(document1, document2);

    when(documentMetadataRepository.findByCreatedAtBefore(any(LocalDateTime.class)))
        .thenReturn(expectedDocuments);

    var result = service.findDocumentMetadataOlderThanTtl(ttl);

    assertThat(result).hasSize(2);
    assertThat(result).containsExactlyInAnyOrder(document1, document2);
    verify(documentMetadataRepository).findByCreatedAtBefore(any(LocalDateTime.class));
  }

  @Test
  void testDeleteByApplicationIds() {
    var applicationId1 = RandomString.make();
    var applicationId2 = RandomString.make();
    var applicationIds = Set.of(applicationId1, applicationId2);

    service.deleteByApplicationIds(applicationIds);

    verify(documentMetadataRepository).deleteByApplicationIdIn(applicationIds);
  }
}
