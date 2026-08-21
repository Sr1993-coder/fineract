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
package org.apache.fineract.portfolio.charge.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.apache.fineract.infrastructure.core.data.EnumOptionData;
import org.apache.fineract.portfolio.charge.domain.ChargeAppliesTo;
import org.apache.fineract.portfolio.charge.domain.ChargeCalculationType;
import org.apache.fineract.portfolio.charge.domain.ChargePaymentMode;
import org.apache.fineract.portfolio.charge.domain.ChargeTimeType;
import org.apache.fineract.portfolio.common.domain.PeriodFrequencyType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class ChargeEnumerationsTest {

    @ParameterizedTest
    @CsvSource({ "1,chargeTimeType.disbursement,Disbursement", "2,chargeTimeType.specifiedDueDate,Specified due date",
            "9,chargeTimeType.overdueInstallment,Overdue Fees", "12,chargeTimeType.tranchedisbursement,Tranche Disbursement",
            "16,chargeTimeType.savingsNoActivityFee,Saving No Activity Fee" })
    void chargeTimeTypeIsMappedFromItsPersistedValue(final int id, final String code, final String description) {
        final EnumOptionData option = ChargeEnumerations.chargeTimeType(id);

        assertThat(option.getId()).isEqualTo(id);
        assertThat(option.getCode()).isEqualTo(code);
        assertThat(option.getValue()).isEqualTo(description);
    }

    @Test
    void unknownChargeTimeTypeIsMappedToInvalid() {
        final EnumOptionData option = ChargeEnumerations.chargeTimeType(99);

        assertThat(option.getId()).isZero();
        assertThat(option.getCode()).isEqualTo(ChargeTimeType.INVALID.getCode());
        assertThat(option.getValue()).isEqualTo("Invalid");
    }

    @Test
    void savingsClosureIsMappedEvenThoughItIsHiddenFromDropdowns() {
        final EnumOptionData option = ChargeEnumerations.chargeTimeType(ChargeTimeType.SAVINGS_CLOSURE);

        assertThat(option.getCode()).isEqualTo(ChargeTimeType.SAVINGS_CLOSURE.getCode());
        assertThat(option.getValue()).isEqualTo("Savings Closure");
    }

    @ParameterizedTest
    @EnumSource(value = ChargeAppliesTo.class, names = { "LOAN", "SAVINGS", "CLIENT", "SHARES", "WORKING_CAPITAL_LOAN" })
    void chargeAppliesToKeepsIdAndCodeOfTheEnum(final ChargeAppliesTo appliesTo) {
        final EnumOptionData option = ChargeEnumerations.chargeAppliesTo(appliesTo);

        assertThat(option.getId()).isEqualTo(appliesTo.getValue().longValue());
        assertThat(option.getCode()).isEqualTo(appliesTo.getCode());
        assertThat(option.getValue()).isNotBlank();
    }

    @Test
    void unknownChargeAppliesToIsMappedToInvalid() {
        assertThat(ChargeEnumerations.chargeAppliesTo(42).getCode()).isEqualTo(ChargeAppliesTo.INVALID.getCode());
    }

    @ParameterizedTest
    @CsvSource({ "1,Flat", "2,% Amount", "3,% Loan Amount + Interest", "4,% Interest", "5,% Disbursement Amount" })
    void chargeCalculationTypeDescriptions(final int id, final String description) {
        assertThat(ChargeEnumerations.chargeCalculationType(id).getValue()).isEqualTo(description);
    }

    @Test
    void unknownChargeCalculationTypeIsMappedToInvalid() {
        final EnumOptionData option = ChargeEnumerations.chargeCalculationType(ChargeCalculationType.INVALID);

        assertThat(option.getId()).isZero();
        assertThat(option.getValue()).isEqualTo("Invalid");
    }

    @Test
    void chargePaymentModeDefaultsToRegular() {
        assertThat(ChargeEnumerations.chargePaymentMode(ChargePaymentMode.ACCOUNT_TRANSFER).getValue()).isEqualTo("Account transfer");
        assertThat(ChargeEnumerations.chargePaymentMode(ChargePaymentMode.REGULAR).getValue()).isEqualTo("Regular");
        // any value that is not account transfer resolves to the regular payment mode
        assertThat(ChargeEnumerations.chargePaymentMode(5).getValue()).isEqualTo("Regular");
    }

    @ParameterizedTest
    @CsvSource({ "0,Daily", "1,Weekly", "2,Monthly", "3,Yearly" })
    void feeFrequencyTypeDescriptions(final int id, final String description) {
        assertThat(ChargeEnumerations.feeFrequencyType(id).getValue()).isEqualTo(description);
    }

    @Test
    void wholeTermFeeFrequencyIsSupported() {
        assertThat(ChargeEnumerations.feeFrequencyType(PeriodFrequencyType.WHOLE_TERM).getValue()).isEqualTo("Whole term");
    }

    @Test
    void invalidFeeFrequencyIsRejected() {
        assertThatThrownBy(() -> ChargeEnumerations.feeFrequencyType(PeriodFrequencyType.INVALID))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
