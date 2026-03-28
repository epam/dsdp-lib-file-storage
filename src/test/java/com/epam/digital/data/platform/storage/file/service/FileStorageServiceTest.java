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

package com.epam.digital.data.platform.storage.file.service;

import com.epam.digital.data.platform.integration.ceph.model.CephObjectMetadata;
import com.epam.digital.data.platform.integration.ceph.service.CephService;
import com.epam.digital.data.platform.storage.file.dto.BaseFileMetadataDto;
import com.epam.digital.data.platform.storage.file.dto.BaseFileMetadataDto.BaseUserMetadataHeaders;
import com.epam.digital.data.platform.storage.file.dto.FileObjectDto;
import com.epam.digital.data.platform.storage.file.repository.FileRepositoryImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileStorageServiceTest {

  private static final String KEY = "key";
  private static final String BUCKET = "bucket";
  private static final String CONTENT_TYPE = "contentType";
  private static final long CONTENT_LENGTH = 5L;

  private Map<String, String> userMetadata;
  private CephObjectMetadata metadata;

  @Mock
  private CephService cephService;
  private FileStorageService instance;

  @BeforeEach
  void init() {
    var keyProvider = new FormDataFileKeyProviderImpl();
    var repository = FileRepositoryImpl.builder()
        .cephBucketName(BUCKET)
        .cephService(cephService)
        .build();
    instance = FileStorageService.builder()
        .keyProvider(keyProvider)
        .repository(repository)
        .build();
    userMetadata = new HashMap<>();
    userMetadata.put("checksum", "sha256");
    userMetadata.put(BaseUserMetadataHeaders.ID.getName(), KEY);
    metadata = new CephObjectMetadata(CONTENT_LENGTH, CONTENT_TYPE, userMetadata);
  }

  @Test
  void shouldPassRightArgumentsToCephService() {
    when(cephService.put(eq(BUCKET), eq(KEY), eq(CONTENT_TYPE), eq(CONTENT_LENGTH), eq(userMetadata),
        any(InputStream.class))).thenReturn(metadata);

    var result = instance.save(KEY, content());

    assertThat(result.getContentLength()).isEqualTo(CONTENT_LENGTH);
    assertThat(result.getContentType()).isEqualTo(CONTENT_TYPE);
    assertThat(result.getUserMetadata()).isEqualTo(userMetadata);
    assertThat(result.getFilename()).isNull();
    assertThat(result.getId()).isEqualTo(KEY);
  }

  @Test
  void shouldGenerateKeyUsingKeyProvider() {
    var generatedKey = "process/processInstanceId/fileId";
    userMetadata.put(BaseUserMetadataHeaders.ID.getName(), generatedKey);
    when(cephService.put(eq(BUCKET), eq(generatedKey), eq(CONTENT_TYPE), eq(CONTENT_LENGTH),
        eq(userMetadata),
        any(InputStream.class))).thenReturn(metadata);

    String processInstanceId = "processInstanceId";
    String fileId = "fileId";
    var result = instance.save(processInstanceId, fileId, content());

    assertThat(result.getContentLength()).isEqualTo(CONTENT_LENGTH);
    assertThat(result.getContentType()).isEqualTo(CONTENT_TYPE);
    assertThat(result.getUserMetadata()).isEqualTo(userMetadata);
    assertThat(result.getFilename()).isNull();
    assertThat(result.getId()).isEqualTo(generatedKey);
  }

  @Test
  void shouldSetUserMetadataByKey() {
    when(cephService.setUserMetadata(BUCKET, KEY, userMetadata)).thenReturn(metadata);

    var result = instance.setUserMetadata(KEY, userMetadata);

    assertThat(result.getContentLength()).isEqualTo(CONTENT_LENGTH);
    assertThat(result.getContentType()).isEqualTo(CONTENT_TYPE);
    assertThat(result.getUserMetadata()).isEqualTo(userMetadata);
    assertThat(result.getFilename()).isNull();
    assertThat(result.getId()).isEqualTo(KEY);
  }

  @Test
  void shouldGenerateKeyUsingKeyProviderToSetUserMetadata() {
    var generatedKey = "process/processInstanceId/fileId";
    userMetadata.put(BaseUserMetadataHeaders.ID.getName(), generatedKey);
    when(cephService.setUserMetadata(BUCKET, KEY, userMetadata)).thenReturn(metadata);

    var result = instance.setUserMetadata(KEY, userMetadata);

    assertThat(result.getContentLength()).isEqualTo(CONTENT_LENGTH);
    assertThat(result.getContentType()).isEqualTo(CONTENT_TYPE);
    assertThat(result.getUserMetadata()).isEqualTo(userMetadata);
    assertThat(result.getFilename()).isNull();
    assertThat(result.getId()).isEqualTo(generatedKey);
  }

  private FileObjectDto content() {
    var fileMetadata = new BaseFileMetadataDto(CONTENT_LENGTH, CONTENT_TYPE, userMetadata);
    var content = new ByteArrayInputStream(new byte[]{'H', 'e', 'l', 'l', 'o'});
    return FileObjectDto.builder()
        .content(content)
        .metadata(fileMetadata)
        .build();
  }
}