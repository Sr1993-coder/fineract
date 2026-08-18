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

import java.util.stream.Stream;
import org.apache.fineract.infrastructure.core.data.EnumOptionData;
import org.apache.fineract.portfolio.charge.domain.ChargeAppliesTo;
import org.apache.fineract.portfolio.charge.domain.ChargeCalculationType;
import org.apache.fineract.portfolio.charge.domain.ChargePaymentMode;
import org.apache.fineract.portfolio.charge.domain.ChargeTimeType;
import org.apache.fineract.portfolio.common.domain.PeriodFrequencyType;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ChargeEnumerationsTest {

    @ParameterizedTest
    @MethodSource("timeTypes")
    void chargeTimeTypeContainsStableApiMetadata(ChargeTimeType type, String description) {
        assertOption(ChargeEnumerations.chargeTimeType(type), type.getValue().longValue(), type.getCode(), description);
        assertOption(ChargeEnumerations.chargeTimeType(type.getValue()), type.getValue().longValue(), type.getCode(), description);
    }

    static Stream<Arguments> timeTypes() {
        return Stream.of(Arguments.of(ChargeTimeType.DISBURSEMENT, "Disbursement"),
                Arguments.of(ChargeTimeType.SPECIFIED_DUE_DATE, "Specified due date"),
                Arguments.of(ChargeTimeType.SAVINGS_ACTIVATION, "Savings Activation"),
                Arguments.of(ChargeTimeType.SAVINGS_CLOSURE, "Savings Closure"),
                Arguments.of(ChargeTimeType.WITHDRAWAL_FEE, "Withdrawal Fee"), Arguments.of(ChargeTimeType.ANNUAL_FEE, "Annual Fee"),
                Arguments.of(ChargeTimeType.MONTHLY_FEE, "Monthly Fee"), Arguments.of(ChargeTimeType.WEEKLY_FEE, "Weekly Fee"),
                Arguments.of(ChargeTimeType.INSTALMENT_FEE, "Installment Fee"),
                Arguments.of(ChargeTimeType.OVERDUE_INSTALLMENT, "Overdue Fees"),
                Arguments.of(ChargeTimeType.OVERDRAFT_FEE, "Overdraft Fee"),
                Arguments.of(ChargeTimeType.TRANCHE_DISBURSEMENT, "Tranche Disbursement"),
                Arguments.of(ChargeTimeType.SHAREACCOUNT_ACTIVATION, "Share Account Activate"),
                Arguments.of(ChargeTimeType.SHARE_PURCHASE, "Share Purchase"), Arguments.of(ChargeTimeType.SHARE_REDEEM, "Share Redeem"),
                Arguments.of(ChargeTimeType.SAVINGS_NOACTIVITY_FEE, "Saving No Activity Fee"));
    }

    @ParameterizedTest
    @MethodSource("appliesToTypes")
    void chargeAppliesToContainsStableApiMetadata(ChargeAppliesTo type, String description) {
        assertOption(ChargeEnumerations.chargeAppliesTo(type), type.getValue().longValue(), type.getCode(), description);
        assertOption(ChargeEnumerations.chargeAppliesTo(type.getValue()), type.getValue().longValue(), type.getCode(), description);
    }

    static Stream<Arguments> appliesToTypes() {
        return Stream.of(Arguments.of(ChargeAppliesTo.LOAN, "Loan"), Arguments.of(ChargeAppliesTo.SAVINGS, "Savings"),
                Arguments.of(ChargeAppliesTo.CLIENT, "Client"), Arguments.of(ChargeAppliesTo.SHARES, "Shares"),
                Arguments.of(ChargeAppliesTo.WORKING_CAPITAL_LOAN, "Working Capital Loan"));
    }

    @ParameterizedTest
    @MethodSource("calculationTypes")
    void chargeCalculationTypeContainsStableApiMetadata(ChargeCalculationType type, String description) {
        assertOption(ChargeEnumerations.chargeCalculationType(type), type.getValue().longValue(), type.getCode(), description);
        assertOption(ChargeEnumerations.chargeCalculationType(type.getValue()), type.getValue().longValue(), type.getCode(), description);
    }

    static Stream<Arguments> calculationTypes() {
        return Stream.of(Arguments.of(ChargeCalculationType.FLAT, "Flat"),
                Arguments.of(ChargeCalculationType.PERCENT_OF_AMOUNT, "% Amount"),
                Arguments.of(ChargeCalculationType.PERCENT_OF_AMOUNT_AND_INTEREST, "% Loan Amount + Interest"),
                Arguments.of(ChargeCalculationType.PERCENT_OF_INTEREST, "% Interest"),
                Arguments.of(ChargeCalculationType.PERCENT_OF_DISBURSEMENT_AMOUNT, "% Disbursement Amount"));
    }

    @ParameterizedTest
    @MethodSource("paymentModes")
    void chargePaymentModeContainsStableApiMetadata(ChargePaymentMode type, String description) {
        assertOption(ChargeEnumerations.chargePaymentMode(type), type.getValue().longValue(), type.getCode(), description);
        assertOption(ChargeEnumerations.chargePaymentMode(type.getValue()), type.getValue().longValue(), type.getCode(), description);
    }

    static Stream<Arguments> paymentModes() {
        return Stream.of(Arguments.of(ChargePaymentMode.REGULAR, "Regular"),
                Arguments.of(ChargePaymentMode.ACCOUNT_TRANSFER, "Account transfer"));
    }

    @ParameterizedTest
    @MethodSource("frequencies")
    void feeFrequencyContainsStableApiMetadata(PeriodFrequencyType type, String description) {
        assertOption(ChargeEnumerations.feeFrequencyType(type), type.getValue().longValue(), type.getCode(), description);
        assertOption(ChargeEnumerations.feeFrequencyType(type.getValue()), type.getValue().longValue(), type.getCode(), description);
    }

    static Stream<Arguments> frequencies() {
        return Stream.of(Arguments.of(PeriodFrequencyType.DAYS, "Daily"), Arguments.of(PeriodFrequencyType.WEEKS, "Weekly"),
                Arguments.of(PeriodFrequencyType.MONTHS, "Monthly"), Arguments.of(PeriodFrequencyType.YEARS, "Yearly"),
                Arguments.of(PeriodFrequencyType.WHOLE_TERM, "Whole term"));
    }

    @org.junit.jupiter.api.Test
    void invalidIdsUseInvalidOptionsAndUnsupportedFrequencyFails() {
        assertOption(ChargeEnumerations.chargeTimeType(-1), 0L, ChargeTimeType.INVALID.getCode(), "Invalid");
        assertOption(ChargeEnumerations.chargeAppliesTo(-1), 0L, ChargeAppliesTo.INVALID.getCode(), "Invalid");
        assertOption(ChargeEnumerations.chargeCalculationType(-1), 0L, ChargeCalculationType.INVALID.getCode(), "Invalid");
        assertOption(ChargeEnumerations.chargePaymentMode(99), 0L, ChargePaymentMode.REGULAR.getCode(), "Regular");
        assertThat(org.junit.jupiter.api.Assertions
                .assertThrows(UnsupportedOperationException.class, () -> ChargeEnumerations.feeFrequencyType(PeriodFrequencyType.INVALID))
                .getMessage()).contains("not supported");
    }

    private static void assertOption(EnumOptionData actual, long id, String code, String description) {
        assertThat(actual.getId()).isEqualTo(id);
        assertThat(actual.getCode()).isEqualTo(code);
        assertThat(actual.getValue()).isEqualTo(description);
    }
}
