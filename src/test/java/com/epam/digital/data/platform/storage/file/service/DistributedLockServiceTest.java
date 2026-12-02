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

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DistributedLockServiceTest {

  @Mock
  private EntityManager entityManager;

  @Mock
  private Query query;

  @InjectMocks
  private DistributedLockService distributedLockService;

  @BeforeEach
  void setUp() {
    lenient().when(entityManager.createNativeQuery(anyString())).thenReturn(query);
    lenient().when(query.setParameter(anyString(), any())).thenReturn(query);
  }

  @Test
  void tryAcquireLock_shouldReturnTrue_whenLockIsAcquired() {
    // Given
    String lockKey = "lock";
    when(query.getSingleResult()).thenReturn(true);

    // When
    boolean result = distributedLockService.tryAcquireLock(lockKey);

    // Then
    assertTrue(result);
    verify(entityManager).createNativeQuery("SELECT pg_try_advisory_xact_lock(:lockKey)");
    verify(query).setParameter("lockKey", (long) lockKey.hashCode());
    verify(query).getSingleResult();
  }

  @Test
  void tryAcquireLock_shouldReturnFalse_whenLockIsAlreadyHeld() {
    // Given
    String lockKey = "lock";
    when(query.getSingleResult()).thenReturn(false);

    // When
    boolean result = distributedLockService.tryAcquireLock(lockKey);

    // Then
    assertFalse(result);
    verify(entityManager).createNativeQuery("SELECT pg_try_advisory_xact_lock(:lockKey)");
    verify(query).setParameter("lockKey", (long) lockKey.hashCode());
    verify(query).getSingleResult();
  }

  @Test
  void tryAcquireLock_shouldReturnFalse_whenExceptionOccurs() {
    // Given
    String lockKey = "lock";
    when(query.getSingleResult()).thenThrow(new RuntimeException("Database error"));

    // When
    boolean result = distributedLockService.tryAcquireLock(lockKey);

    // Then
    assertFalse(result);
    verify(entityManager).createNativeQuery("SELECT pg_try_advisory_xact_lock(:lockKey)");
    verify(query).setParameter("lockKey", (long) lockKey.hashCode());
    verify(query).getSingleResult();
  }
}
