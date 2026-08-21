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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ChargePaymentModeTest {

    @Test
    void fromIntResolvesAccountTransfer() {
        assertThat(ChargePaymentMode.fromInt(1)).isEqualTo(ChargePaymentMode.ACCOUNT_TRANSFER);
    }

    @ParameterizedTest
    @ValueSource(ints = { 0, 2, -1 })
    void fromIntFallsBackToRegularForAnythingElse(final int value) {
        assertThat(ChargePaymentMode.fromInt(value)).isEqualTo(ChargePaymentMode.REGULAR);
    }

    @Test
    void accountTransferPredicate() {
        assertThat(ChargePaymentMode.ACCOUNT_TRANSFER.isPaymentModeAccountTransfer()).isTrue();
        assertThat(ChargePaymentMode.REGULAR.isPaymentModeAccountTransfer()).isFalse();
    }

    @Test
    void validValuesContainBothModes() {
        assertThat(ChargePaymentMode.validValues()).containsExactly(0, 1);
    }

    @Test
    void codesAreStableApiContract() {
        assertThat(ChargePaymentMode.REGULAR.getCode()).isEqualTo("chargepaymentmode.regular");
        assertThat(ChargePaymentMode.ACCOUNT_TRANSFER.getCode()).isEqualTo("chargepaymentmode.accounttransfer");
    }
}
