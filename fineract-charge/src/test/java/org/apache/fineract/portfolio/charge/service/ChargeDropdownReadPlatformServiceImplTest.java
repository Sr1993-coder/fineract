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

import java.util.List;
import org.apache.fineract.infrastructure.core.data.EnumOptionData;
import org.apache.fineract.portfolio.charge.domain.ChargeAppliesTo;
import org.apache.fineract.portfolio.charge.domain.ChargeCalculationType;
import org.apache.fineract.portfolio.charge.domain.ChargePaymentMode;
import org.apache.fineract.portfolio.charge.domain.ChargeTimeType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ChargeDropdownReadPlatformServiceImplTest {

    private final ChargeDropdownReadPlatformServiceImpl service = new ChargeDropdownReadPlatformServiceImpl();

    private static List<Long> ids(final List<EnumOptionData> options) {
        return options.stream().map(EnumOptionData::getId).toList();
    }

    @Test
    void applicableToTypesExcludeTheInvalidPlaceholder() {
        assertThat(ids(service.retrieveApplicableToTypes())).containsExactly(1L, 2L, 3L, 4L, 5L)
                .doesNotContain(ChargeAppliesTo.INVALID.getValue().longValue());
    }

    @Test
    void collectionTimeTypesExcludeInvalidAndSavingsClosure() {
        final List<Long> ids = ids(service.retrieveCollectionTimeTypes());

        assertThat(ids).doesNotContain(ChargeTimeType.INVALID.getValue().longValue(),
                ChargeTimeType.SAVINGS_CLOSURE.getValue().longValue());
        assertThat(ids).hasSize(ChargeTimeType.values().length - 2).contains(ChargeTimeType.DISBURSEMENT.getValue().longValue(),
                ChargeTimeType.SAVINGS_NOACTIVITY_FEE.getValue().longValue());
    }

    @Test
    void productSpecificDropdownsOnlyOfferSupportedCombinations() {
        assertThat(ids(service.retrieveLoanCollectionTimeTypes())).containsExactly(1L, 2L, 8L, 9L, 12L);
        assertThat(ids(service.retrieveLoanCalculationTypes())).containsExactly(1L, 2L, 3L, 4L, 5L);

        assertThat(ids(service.retrieveSavingsCalculationTypes())).containsExactly(1L, 2L);
        assertThat(ids(service.retrieveSavingsCollectionTimeTypes())).containsExactly(2L, 3L, 5L, 6L, 7L, 11L, 10L, 16L)
                .doesNotContain(ChargeTimeType.SAVINGS_CLOSURE.getValue().longValue());

        assertThat(ids(service.retrieveClientCalculationTypes())).containsExactly(1L);
        assertThat(ids(service.retrieveClientCollectionTimeTypes())).containsExactly(2L);

        assertThat(ids(service.retrieveSharesCalculationTypes())).containsExactly(1L, 2L);
        assertThat(ids(service.retrieveSharesCollectionTimeTypes())).containsExactly(13L, 14L, 15L);

        assertThat(ids(service.retrievePaymentModes())).containsExactly(0L, 1L);
    }

    @Test
    void workingCapitalLoanOnlyOffersFlatCalculationWhenNoTimeTypeIsGiven() {
        assertThat(service.retrieveCalculationTypes(ChargeAppliesTo.WORKING_CAPITAL_LOAN, null))
                .containsExactly(ChargeEnumerations.chargeCalculationType(ChargeCalculationType.FLAT));
    }

    @Test
    void workingCapitalLoanOnlyOffersFlatCalculationForSpecifiedDueDate() {
        assertThat(service.retrieveCalculationTypes(ChargeAppliesTo.WORKING_CAPITAL_LOAN, ChargeTimeType.SPECIFIED_DUE_DATE))
                .containsExactly(ChargeEnumerations.chargeCalculationType(ChargeCalculationType.FLAT));
    }

    @ParameterizedTest
    @EnumSource(value = ChargeTimeType.class, names = { "DISBURSEMENT", "INSTALMENT_FEE", "OVERDUE_INSTALLMENT", "WITHDRAWAL_FEE" })
    void workingCapitalLoanOffersNoCalculationTypeForUnsupportedTimeTypes(final ChargeTimeType timeType) {
        assertThat(service.retrieveCalculationTypes(ChargeAppliesTo.WORKING_CAPITAL_LOAN, timeType)).isEmpty();
    }

    @Test
    void workingCapitalLoanRestrictsTimeTypesAndPaymentModes() {
        assertThat(ids(service.retrieveCollectionTimeTypes(ChargeAppliesTo.WORKING_CAPITAL_LOAN)))
                .containsExactly(ChargeTimeType.SPECIFIED_DUE_DATE.getValue().longValue());
        assertThat(ids(service.retrievePaymentModes(ChargeAppliesTo.WORKING_CAPITAL_LOAN)))
                .containsExactly(ChargePaymentMode.REGULAR.getValue().longValue());
    }

    @ParameterizedTest
    @EnumSource(value = ChargeAppliesTo.class, names = { "LOAN", "SAVINGS", "CLIENT", "SHARES" })
    void nonWorkingCapitalChargesFallBackToTheGenericDropdowns(final ChargeAppliesTo appliesTo) {
        assertThat(service.retrieveCalculationTypes(appliesTo, ChargeTimeType.DISBURSEMENT)).isEqualTo(service.retrieveCalculationTypes());
        assertThat(service.retrieveCollectionTimeTypes(appliesTo)).isEqualTo(service.retrieveCollectionTimeTypes());
        assertThat(service.retrievePaymentModes(appliesTo)).isEqualTo(service.retrievePaymentModes());
    }
}
