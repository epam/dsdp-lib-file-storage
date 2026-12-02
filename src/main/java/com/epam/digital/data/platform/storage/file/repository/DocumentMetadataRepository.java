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

package com.epam.digital.data.platform.storage.file.repository;


import com.epam.digital.data.platform.storage.file.dto.DocumentMetadata;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repository for DocumentMetadata entities.
 * Manages the relationship between applications and their associated documents.
 */
@Repository
@ConditionalOnProperty(prefix = "data-platform.datasource", name = "url")
public interface DocumentMetadataRepository extends JpaRepository<DocumentMetadata, Long> {

  @Query("SELECT a.documentId FROM DocumentMetadata a WHERE a.applicationId = :applicationId")
  List<String> findDocumentIdByApplicationId(String applicationId);

  /**
   * Find DocumentMetadata by document ID.
   *
   * @param documentId the document ID
   * @return optional containing the DocumentMetadata, or empty if not found
   */
  Optional<DocumentMetadata> findByDocumentId(String documentId);

  /**
   * Find DocumentMetadatas by a list of document IDs.
   *
   * @param documentIds the collection of document IDs
   * @return a list of DocumentMetadatas matching the provided document IDs
   */
  List<DocumentMetadata> findByDocumentIdIn(Collection<String> documentIds);

  /**
   * Find document IDs of DocumentMetadatas created before a certain threshold.
   *
   * @param dateNow the LocalDateTime threshold
   * @return a list of document IDs
   */
  @Query("""
    SELECT a
    FROM DocumentMetadata a
    WHERE a.createdAt < :dateNow
  """)
  List<DocumentMetadata> findByCreatedAtBefore(LocalDateTime dateNow);

  /**
   * Delete DocumentMetadata by a collection of application IDs.
   *
   * @param applicationIds the collection of application IDs
   * @return the number of entities deleted
   */
  @Transactional
  long deleteByApplicationIdIn(Collection<String> applicationIds);

  /**
   * Delete DocumentMetadatas by a collection of document IDs.
   *
   * @param documentIds the collection of document IDs
   * @return the number of entities deleted
   */
  @Transactional
  long deleteByDocumentIdIn(Collection<String> documentIds);
}
