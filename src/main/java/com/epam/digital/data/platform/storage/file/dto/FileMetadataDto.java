/*
 * Copyright 2021 EPAM Systems.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

package com.epam.digital.data.platform.storage.file.dto;


import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@Data
public class FileMetadataDto {

  private Long contentLength;
  private String contentType;
  private Map<String, String> userMetadata = new LinkedHashMap<>();

  public FileMetadataDto(Long contentLength, String contentType, Map<String, String> userMetadata) {
    this.contentLength = contentLength;
    this.contentType = contentType;
    this.userMetadata = new LinkedHashMap<>(Objects.requireNonNullElseGet(userMetadata, LinkedHashMap::new));
  }

  public FileMetadataDto(String contentType, Map<String, String> userMetadata) {
    this.contentType = contentType;
    this.userMetadata = new LinkedHashMap<>(Objects.requireNonNullElseGet(userMetadata, LinkedHashMap::new));
  }

  @Builder
  public FileMetadataDto(Long contentLength, String contentType, String id, String checksum,
                         String filename, String fieldName, String formKey) {
    this.contentLength = contentLength;
    this.contentType = contentType;
    putIfNotNull(UserMetadataHeaders.ID, id);
    putIfNotNull(UserMetadataHeaders.CHECKSUM, checksum);
    putIfNotNull(UserMetadataHeaders.FILENAME, filename);
    putIfNotNull(UserMetadataHeaders.FIELD_NAME, fieldName);
    putIfNotNull(UserMetadataHeaders.FORM_KEY, formKey);
  }

  private void putIfNotNull(UserMetadataHeaders header, String value) {
    if (value != null) {
      userMetadata.put(header.getValue(), value);
    }
  }

  public String getId() {
    return userMetadata.get(UserMetadataHeaders.ID.getValue());
  }

  public String getChecksum() {
    return userMetadata.get(UserMetadataHeaders.CHECKSUM.getValue());
  }

  public String getFilename() {
    return userMetadata.get(UserMetadataHeaders.FILENAME.getValue());
  }

  public String getFieldName() {
    return userMetadata.get(UserMetadataHeaders.FIELD_NAME.getValue());
  }

  public String getFormKey() {
    return userMetadata.get(UserMetadataHeaders.FORM_KEY.getValue());
  }

  @Getter
  @RequiredArgsConstructor
  public enum UserMetadataHeaders {

    ID("id"),
    CHECKSUM("checksum"),
    FILENAME("filename"),
    FIELD_NAME("fieldName"),
    FORM_KEY("formKey");

    private final String value;

  }
}
