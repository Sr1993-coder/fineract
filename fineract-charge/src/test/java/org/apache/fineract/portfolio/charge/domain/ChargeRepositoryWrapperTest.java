/**
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements. See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership. The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.fineract.portfolio.charge.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.apache.fineract.portfolio.charge.exception.ChargeIsNotActiveException;
import org.apache.fineract.portfolio.charge.exception.ChargeNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class ChargeRepositoryWrapperTest {

    private final ChargeRepository repository = Mockito.mock(ChargeRepository.class);
    private final ChargeRepositoryWrapper underTest = new ChargeRepositoryWrapper(repository);

    @Test
    void missingAndDeletedChargesAreNotFound() {
        when(repository.findById(7L)).thenReturn(Optional.empty());
        ChargeNotFoundException missing = assertThrows(ChargeNotFoundException.class, () -> underTest.findOneWithNotFoundDetection(7L));
        assertThat(missing.getDefaultUserMessageArgs()).containsExactly(7L);

        Charge deleted = Mockito.mock(Charge.class);
        when(deleted.isDeleted()).thenReturn(true);
        when(repository.findById(8L)).thenReturn(Optional.of(deleted));
        ChargeNotFoundException softDeleted = assertThrows(ChargeNotFoundException.class,
                () -> underTest.findOneWithNotFoundDetection(8L));
        assertThat(softDeleted.getDefaultUserMessageArgs()).containsExactly(8L);
    }

    @Test
    void inactiveChargeIncludesItsIdentityAndName() {
        Charge inactive = Mockito.mock(Charge.class);
        when(inactive.isDeleted()).thenReturn(false);
        when(inactive.isActive()).thenReturn(false);
        when(inactive.getName()).thenReturn("Inactive fee");
        when(repository.findById(9L)).thenReturn(Optional.of(inactive));

        ChargeIsNotActiveException exception = assertThrows(ChargeIsNotActiveException.class,
                () -> underTest.findOneWithNotFoundDetection(9L));
        assertThat(exception.getDefaultUserMessageArgs()).containsExactly("Inactive fee", 9L);
        assertThat(exception.getDefaultUserMessage()).contains("Inactive fee").contains("9");
    }

    @Test
    void activeChargeIsReturnedUnchanged() {
        Charge active = Mockito.mock(Charge.class);
        when(active.isDeleted()).thenReturn(false);
        when(active.isActive()).thenReturn(true);
        when(repository.findById(10L)).thenReturn(Optional.of(active));

        assertThat(underTest.findOneWithNotFoundDetection(10L)).isSameAs(active);
    }
}
