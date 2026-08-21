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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.apache.fineract.portfolio.charge.exception.ChargeIsNotActiveException;
import org.apache.fineract.portfolio.charge.exception.ChargeNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ChargeRepositoryWrapperTest {

    private static final Long CHARGE_ID = 17L;

    @Mock
    private ChargeRepository repository;

    @Mock
    private Charge charge;

    private ChargeRepositoryWrapper wrapper() {
        return new ChargeRepositoryWrapper(repository);
    }

    @Test
    void returnsTheChargeWhenItExistsAndIsActive() {
        when(repository.findById(CHARGE_ID)).thenReturn(Optional.of(charge));
        when(charge.isDeleted()).thenReturn(false);
        when(charge.isActive()).thenReturn(true);

        assertThat(wrapper().findOneWithNotFoundDetection(CHARGE_ID)).isSameAs(charge);
    }

    @Test
    void throwsNotFoundWhenTheChargeIsAbsent() {
        when(repository.findById(CHARGE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> wrapper().findOneWithNotFoundDetection(CHARGE_ID)).isInstanceOf(ChargeNotFoundException.class);
    }

    @Test
    void throwsNotFoundWhenTheChargeIsSoftDeleted() {
        when(repository.findById(CHARGE_ID)).thenReturn(Optional.of(charge));
        when(charge.isDeleted()).thenReturn(true);

        assertThatThrownBy(() -> wrapper().findOneWithNotFoundDetection(CHARGE_ID)).isInstanceOf(ChargeNotFoundException.class);
    }

    @Test
    void throwsNotActiveWhenTheChargeIsInactive() {
        when(repository.findById(CHARGE_ID)).thenReturn(Optional.of(charge));
        when(charge.isDeleted()).thenReturn(false);
        when(charge.isActive()).thenReturn(false);
        when(charge.getName()).thenReturn("Processing fee");

        assertThatThrownBy(() -> wrapper().findOneWithNotFoundDetection(CHARGE_ID)).isInstanceOf(ChargeIsNotActiveException.class)
                .hasMessageContaining("Processing fee");
    }
}
