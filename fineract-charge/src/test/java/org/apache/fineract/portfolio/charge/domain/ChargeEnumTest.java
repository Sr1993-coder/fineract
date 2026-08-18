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
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ChargeEnumTest {

    @ParameterizedTest
    @MethodSource("appliesToValues")
    void fromIntAndPredicatesDescribeEveryApplicableTarget(ChargeAppliesTo type, int value) {
        assertThat(ChargeAppliesTo.fromInt(value)).isEqualTo(type);
        assertThat(type.getValue()).isEqualTo(value);
        assertThat(type.getCode()).startsWith("chargeAppliesTo.");
    }

    static Stream<Arguments> appliesToValues() {
        return Stream.of(Arguments.of(ChargeAppliesTo.LOAN, 1), Arguments.of(ChargeAppliesTo.SAVINGS, 2),
                Arguments.of(ChargeAppliesTo.CLIENT, 3), Arguments.of(ChargeAppliesTo.SHARES, 4),
                Arguments.of(ChargeAppliesTo.WORKING_CAPITAL_LOAN, 5));
    }

    @Test
    void appliesToPredicatesAndValuesExcludeInvalid() {
        assertThat(ChargeAppliesTo.fromInt(null)).isEqualTo(ChargeAppliesTo.INVALID);
        assertThat(ChargeAppliesTo.fromInt(99)).isEqualTo(ChargeAppliesTo.INVALID);
        assertThat(ChargeAppliesTo.LOAN.isLoanCharge()).isTrue();
        assertThat(ChargeAppliesTo.SAVINGS.isSavingsCharge()).isTrue();
        assertThat(ChargeAppliesTo.CLIENT.isClientCharge()).isTrue();
        assertThat(ChargeAppliesTo.SHARES.isSharesCharge()).isTrue();
        assertThat(ChargeAppliesTo.WORKING_CAPITAL_LOAN.isWorkingCapitalLoanCharge()).isTrue();
        assertArrayEquals(new Object[] { 1, 2, 3, 4, 5 }, ChargeAppliesTo.validValues());
    }

    @ParameterizedTest
    @MethodSource("calculationValues")
    void calculationTypeFromIntAndPredicatesDescribeEveryCalculation(ChargeCalculationType type, int value) {
        assertThat(ChargeCalculationType.fromInt(value)).isEqualTo(type);
        assertThat(type.getValue()).isEqualTo(value);
        assertThat(type.getCode()).startsWith("chargeCalculationType.");
    }

    static Stream<Arguments> calculationValues() {
        return Stream.of(Arguments.of(ChargeCalculationType.FLAT, 1), Arguments.of(ChargeCalculationType.PERCENT_OF_AMOUNT, 2),
                Arguments.of(ChargeCalculationType.PERCENT_OF_AMOUNT_AND_INTEREST, 3),
                Arguments.of(ChargeCalculationType.PERCENT_OF_INTEREST, 4),
                Arguments.of(ChargeCalculationType.PERCENT_OF_DISBURSEMENT_AMOUNT, 5));
    }

    @Test
    void calculationTypeValidSetsAndPredicatesCaptureAllowedCombinations() {
        assertThat(ChargeCalculationType.fromInt(-1)).isEqualTo(ChargeCalculationType.INVALID);
        assertThat(ChargeCalculationType.FLAT.isFlat()).isTrue();
        assertThat(ChargeCalculationType.FLAT.isPercentageBased()).isFalse();
        assertThat(ChargeCalculationType.PERCENT_OF_AMOUNT.isPercentageOfAmount()).isTrue();
        assertThat(ChargeCalculationType.PERCENT_OF_AMOUNT.isPercentageOfInterest()).isFalse();
        assertThat(ChargeCalculationType.PERCENT_OF_AMOUNT_AND_INTEREST.hasInterest()).isTrue();
        assertThat(ChargeCalculationType.PERCENT_OF_INTEREST.hasInterest()).isTrue();
        assertThat(ChargeCalculationType.PERCENT_OF_DISBURSEMENT_AMOUNT.isPercentageBased()).isTrue();
        assertThat(ChargeCalculationType.FLAT.hasInterest()).isFalse();
        assertThat(ChargeCalculationType.PERCENT_OF_AMOUNT.isAllowedSavingsChargeCalculationType()).isTrue();
        assertThat(ChargeCalculationType.PERCENT_OF_AMOUNT.isAllowedClientChargeCalculationType()).isFalse();
        assertArrayEquals(new Object[] { 1, 2, 3, 4, 5 }, ChargeCalculationType.validValuesForLoan());
        assertArrayEquals(new Object[] { 1, 2 }, ChargeCalculationType.validValuesForSavings());
        assertArrayEquals(new Object[] { 1 }, ChargeCalculationType.validValuesForClients());
        assertArrayEquals(new Object[] { 1, 2 }, ChargeCalculationType.validValuesForShares());
        assertArrayEquals(new Object[] { 1 }, ChargeCalculationType.validValuesForShareAccountActivation());
        assertArrayEquals(new Object[] { 1, 5 }, ChargeCalculationType.validValuesForTrancheDisbursement());
        assertThat(ChargeCalculationType.validEnumsForWorkingCapitalLoan()).containsExactly(ChargeCalculationType.FLAT);
        assertThat(ChargeCalculationType.validEnumsForWorkingCapitalLoanSpecifiedDueDate()).containsExactly(ChargeCalculationType.FLAT);
        assertArrayEquals(new Object[] { 1 }, ChargeCalculationType.validValuesForWorkingCapitalLoanSpecifiedDueDate());
    }

    @Test
    void paymentModeMapsValidAndUnknownValues() {
        assertEquals(ChargePaymentMode.REGULAR, ChargePaymentMode.fromInt(0));
        assertEquals(ChargePaymentMode.ACCOUNT_TRANSFER, ChargePaymentMode.fromInt(1));
        assertEquals(ChargePaymentMode.REGULAR, ChargePaymentMode.fromInt(99));
        assertThat(ChargePaymentMode.ACCOUNT_TRANSFER.isPaymentModeAccountTransfer()).isTrue();
        assertArrayEquals(new Object[] { 0, 1 }, ChargePaymentMode.validValues());
    }

    @Test
    void convertersRoundTripValuesAndPreserveNull() {
        ChargeCalculationTypeConverter calculationConverter = new ChargeCalculationTypeConverter();
        ChargePaymentModeConverter paymentConverter = new ChargePaymentModeConverter();

        assertThat(calculationConverter.convertToDatabaseColumn(ChargeCalculationType.PERCENT_OF_AMOUNT)).isEqualTo(2);
        assertThat(calculationConverter.convertToEntityAttribute(5)).isEqualTo(ChargeCalculationType.PERCENT_OF_DISBURSEMENT_AMOUNT);
        assertThat(calculationConverter.convertToDatabaseColumn(null)).isNull();
        assertThat(calculationConverter.convertToEntityAttribute(null)).isNull();

        assertThat(paymentConverter.convertToDatabaseColumn(ChargePaymentMode.ACCOUNT_TRANSFER)).isEqualTo(1);
        assertThat(paymentConverter.convertToEntityAttribute(0)).isEqualTo(ChargePaymentMode.REGULAR);
        assertThat(paymentConverter.convertToDatabaseColumn(null)).isNull();
        assertThat(paymentConverter.convertToEntityAttribute(null)).isNull();
    }
}
