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

class ChargeCalculationTypeTest {

    @ParameterizedTest
    @CsvSource({ "1,FLAT", "2,PERCENT_OF_AMOUNT", "3,PERCENT_OF_AMOUNT_AND_INTEREST", "4,PERCENT_OF_INTEREST",
            "5,PERCENT_OF_DISBURSEMENT_AMOUNT" })
    void fromIntResolvesEveryKnownValue(final int value, final ChargeCalculationType expected) {
        assertThat(ChargeCalculationType.fromInt(value)).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(ints = { 0, 6, -3 })
    void fromIntFallsBackToInvalidForUnknownValues(final int value) {
        assertThat(ChargeCalculationType.fromInt(value)).isEqualTo(ChargeCalculationType.INVALID);
    }

    @ParameterizedTest
    @CsvSource({ "FLAT,false,false", "PERCENT_OF_AMOUNT,true,false", "PERCENT_OF_AMOUNT_AND_INTEREST,true,true",
            "PERCENT_OF_INTEREST,true,true", "PERCENT_OF_DISBURSEMENT_AMOUNT,true,false", "INVALID,false,false" })
    void percentageAndInterestPredicates(final ChargeCalculationType type, final boolean percentageBased, final boolean hasInterest) {
        assertThat(type.isPercentageBased()).isEqualTo(percentageBased);
        assertThat(type.hasInterest()).isEqualTo(hasInterest);
    }

    @Test
    void onlyFlatAndPercentOfAmountAreAllowedForSavings() {
        assertThat(ChargeCalculationType.FLAT.isAllowedSavingsChargeCalculationType()).isTrue();
        assertThat(ChargeCalculationType.PERCENT_OF_AMOUNT.isAllowedSavingsChargeCalculationType()).isTrue();
        assertThat(ChargeCalculationType.PERCENT_OF_INTEREST.isAllowedSavingsChargeCalculationType()).isFalse();
        assertThat(ChargeCalculationType.PERCENT_OF_DISBURSEMENT_AMOUNT.isAllowedSavingsChargeCalculationType()).isFalse();
    }

    @Test
    void onlyFlatIsAllowedForClients() {
        assertThat(ChargeCalculationType.FLAT.isAllowedClientChargeCalculationType()).isTrue();
        assertThat(ChargeCalculationType.PERCENT_OF_AMOUNT.isAllowedClientChargeCalculationType()).isFalse();
    }

    @Test
    void individualTypePredicates() {
        assertThat(ChargeCalculationType.FLAT.isFlat()).isTrue();
        assertThat(ChargeCalculationType.PERCENT_OF_AMOUNT.isPercentageOfAmount()).isTrue();
        assertThat(ChargeCalculationType.PERCENT_OF_AMOUNT_AND_INTEREST.isPercentageOfAmountAndInterest()).isTrue();
        assertThat(ChargeCalculationType.PERCENT_OF_INTEREST.isPercentageOfInterest()).isTrue();
        assertThat(ChargeCalculationType.PERCENT_OF_DISBURSEMENT_AMOUNT.isPercentageOfDisbursementAmount()).isTrue();
        assertThat(ChargeCalculationType.PERCENT_OF_AMOUNT.isPercentageOfDisbursementAmount()).isFalse();
    }

    @Test
    void validValuesPerProductType() {
        assertThat(ChargeCalculationType.validValuesForLoan()).containsExactly(1, 2, 3, 4, 5);
        assertThat(ChargeCalculationType.validValuesForSavings()).containsExactly(1, 2);
        assertThat(ChargeCalculationType.validValuesForShares()).containsExactly(1, 2);
        assertThat(ChargeCalculationType.validValuesForClients()).containsExactly(1);
        assertThat(ChargeCalculationType.validValuesForShareAccountActivation()).containsExactly(1);
        assertThat(ChargeCalculationType.validValuesForTrancheDisbursement()).containsExactly(1, 5);
    }

    @Test
    void workingCapitalLoanSupportsFlatOnly() {
        assertThat(ChargeCalculationType.validEnumsForWorkingCapitalLoan()).containsExactly(ChargeCalculationType.FLAT);
        assertThat(ChargeCalculationType.validEnumsForWorkingCapitalLoanSpecifiedDueDate()).containsExactly(ChargeCalculationType.FLAT);
        assertThat(ChargeCalculationType.validValuesForWorkingCapitalLoanSpecifiedDueDate()).containsExactly(1);
    }
}
