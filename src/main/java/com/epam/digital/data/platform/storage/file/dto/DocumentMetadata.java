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

package com.epam.digital.data.platform.storage.file.dto;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.Map;

@Entity
@Table(name = "application_digital_document",
      uniqueConstraints = @UniqueConstraint(columnNames = {"application_id", "document_id"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentMetadata {
  @Id
  @Column(name = "document_id", nullable = false)
  private String documentId;

  @Column(name = "application_id")
  private String applicationId;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "document_metadata", columnDefinition = "json")
  private Map<String, String> documentMetadata;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;
}
