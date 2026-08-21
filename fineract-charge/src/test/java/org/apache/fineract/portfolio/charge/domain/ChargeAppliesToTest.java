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
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ChargeAppliesToTest {

    @ParameterizedTest
    @CsvSource({ "1,LOAN", "2,SAVINGS", "3,CLIENT", "4,SHARES", "5,WORKING_CAPITAL_LOAN" })
    void fromIntResolvesEveryKnownValue(final int value, final ChargeAppliesTo expected) {
        assertThat(ChargeAppliesTo.fromInt(value)).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(ints = { 0, 6, -1, 99 })
    void fromIntFallsBackToInvalidForUnknownValues(final int value) {
        assertThat(ChargeAppliesTo.fromInt(value)).isEqualTo(ChargeAppliesTo.INVALID);
    }

    @Test
    void fromIntTreatsNullAsInvalid() {
        assertThat(ChargeAppliesTo.fromInt(null)).isEqualTo(ChargeAppliesTo.INVALID);
    }

    @Test
    void predicatesAreMutuallyExclusive() {
        assertThat(ChargeAppliesTo.LOAN.isLoanCharge()).isTrue();
        assertThat(ChargeAppliesTo.LOAN.isSavingsCharge()).isFalse();
        assertThat(ChargeAppliesTo.LOAN.isWorkingCapitalLoanCharge()).isFalse();

        assertThat(ChargeAppliesTo.SAVINGS.isSavingsCharge()).isTrue();
        assertThat(ChargeAppliesTo.CLIENT.isClientCharge()).isTrue();
        assertThat(ChargeAppliesTo.SHARES.isSharesCharge()).isTrue();

        assertThat(ChargeAppliesTo.WORKING_CAPITAL_LOAN.isWorkingCapitalLoanCharge()).isTrue();
        // a working capital loan charge is deliberately NOT a plain loan charge
        assertThat(ChargeAppliesTo.WORKING_CAPITAL_LOAN.isLoanCharge()).isFalse();
    }

    @Test
    void validValuesExposeEveryTypeExceptInvalid() {
        assertThat(ChargeAppliesTo.validValues()).containsExactly(1, 2, 3, 4, 5).doesNotContain(ChargeAppliesTo.INVALID.getValue());
    }

    @Test
    void codesAreStableApiContract() {
        assertThat(ChargeAppliesTo.LOAN.getCode()).isEqualTo("chargeAppliesTo.loan");
        assertThat(ChargeAppliesTo.WORKING_CAPITAL_LOAN.getCode()).isEqualTo("chargeAppliesTo.workingCapitalLoan");
    }
}
