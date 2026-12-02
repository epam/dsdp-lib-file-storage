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
import jakarta.persistence.PersistenceContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service for managing distributed locks using PostgreSQL advisory locks.
 * <p>
 * PostgreSQL transaction-level advisory locks (pg_try_advisory_xact_lock) are automatically
 * released when the transaction ends (commit or rollback). They are ideal for coordinating
 * scheduled tasks across multiple application instances without requiring explicit lock release.
 */
@Service
@Slf4j
public class DistributedLockService {

  @PersistenceContext
  private EntityManager entityManager;

  /**
   * Attempts to acquire a PostgreSQL transaction-level advisory lock.
   * <p>
   * Uses pg_try_advisory_xact_lock which:
   * - Returns immediately (non-blocking)
   * - Returns true if lock was acquired
   * - Returns false if lock is already held by another transaction
   * - Lock is automatically released when the transaction commits or rolls back
   * - No need for explicit unlocking - simplifies code and prevents lock leaks
   *
   * @param lockKey unique identifier for the lock (can be any integer)
   * @return true if a lock was acquired, false if already locked by another transaction
   */
  @Transactional(propagation = Propagation.MANDATORY)
  public boolean tryAcquireLock(String lockKey) {
    var longLockKey = getLockKey(lockKey);
    log.debug("Attempting to acquire transaction-level advisory lock with key: {}", lockKey);

    try {
      Boolean result = (Boolean) entityManager.createNativeQuery(
              "SELECT pg_try_advisory_xact_lock(:lockKey)")
          .setParameter("lockKey", longLockKey)
          .getSingleResult();

      if (Boolean.TRUE.equals(result)) {
        log.debug("Successfully acquired transaction-level advisory lock with key: {}", lockKey);
        return true;
      } else {
        log.debug("Failed to acquire transaction-level advisory lock with key: {} - already locked by " +
            "another transaction", lockKey);
        return false;
      }
    } catch (Exception e) {
      log.error("Error while trying to acquire transaction-level advisory lock with key: {}", lockKey, e);
      return false;
    }
  }

  /**
   * Generates a consistent lock key from a string identifier.
   * Uses hashCode to convert string to long for use with PostgreSQL advisory locks.
   *
   * @param lockName string identifier for the lock
   * @return numeric lock key
   */
  private long getLockKey(String lockName) {
    return Math.absExact((long) lockName.hashCode());
  }
}
