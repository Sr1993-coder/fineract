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
import java.util.function.Supplier;
import org.apache.fineract.portfolio.charge.domain.ChargeAppliesTo;
import org.apache.fineract.portfolio.charge.domain.ChargePaymentMode;
import org.apache.fineract.portfolio.charge.domain.ChargeTimeType;
import org.junit.jupiter.api.Test;

class ChargeDropdownReadPlatformServiceImplTest {

    private final ChargeDropdownReadPlatformServiceImpl underTest = new ChargeDropdownReadPlatformServiceImpl();

    @Test
    void genericListsContainOnlyTheSupportedOptions() {
        assertCodes(underTest::retrieveCalculationTypes, "chargeCalculationType.flat", "chargeCalculationType.percent.of.amount",
                "chargeCalculationType.percent.of.amount.and.interest", "chargeCalculationType.percent.of.interest",
                "chargeCalculationType.percent.of.disbursement.amount");
        assertCodes(underTest::retrieveLoanCalculationTypes, "chargeCalculationType.flat", "chargeCalculationType.percent.of.amount",
                "chargeCalculationType.percent.of.amount.and.interest", "chargeCalculationType.percent.of.interest",
                "chargeCalculationType.percent.of.disbursement.amount");
        assertCodes(underTest::retrieveApplicableToTypes, "chargeAppliesTo.loan", "chargeAppliesTo.savings", "chargeAppliesTo.client",
                "chargeAppliesTo.shares", "chargeAppliesTo.workingCapitalLoan");
        assertCodes(underTest::retrievePaymentModes, "chargepaymentmode.regular", "chargepaymentmode.accounttransfer");
        assertCodes(underTest::retrieveLoanCollectionTimeTypes, "chargeTimeType.disbursement", "chargeTimeType.specifiedDueDate",
                "chargeTimeType.instalmentFee", "chargeTimeType.overdueInstallment", "chargeTimeType.tranchedisbursement");
        assertCodes(underTest::retrieveSavingsCalculationTypes, "chargeCalculationType.flat", "chargeCalculationType.percent.of.amount");
        assertCodes(underTest::retrieveSavingsCollectionTimeTypes, "chargeTimeType.specifiedDueDate", "chargeTimeType.savingsActivation",
                "chargeTimeType.withdrawalFee", "chargeTimeType.annualFee", "chargeTimeType.monthlyFee", "chargeTimeType.weeklyFee",
                "chargeTimeType.overdraftFee", "chargeTimeType.savingsNoActivityFee");
        assertCodes(underTest::retrieveClientCalculationTypes, "chargeCalculationType.flat");
        assertCodes(underTest::retrieveClientCollectionTimeTypes, "chargeTimeType.specifiedDueDate");
        assertCodes(underTest::retrieveSharesCalculationTypes, "chargeCalculationType.flat", "chargeCalculationType.percent.of.amount");
        assertCodes(underTest::retrieveSharesCollectionTimeTypes, "chargeTimeType.activation", "chargeTimeType.sharespurchase",
                "chargeTimeType.sharesredeem");
        assertThat(underTest.retrieveCollectionTimeTypes()).extracting("code").doesNotContain("chargeTimeType.invalid",
                "chargeTimeType.savingsClosure");
    }

    @Test
    void workingCapitalOverloadsUseSpecifiedDueDateRules() {
        assertCodes(() -> underTest.retrieveCalculationTypes(ChargeAppliesTo.WORKING_CAPITAL_LOAN, null), "chargeCalculationType.flat");
        assertCodes(() -> underTest.retrieveCalculationTypes(ChargeAppliesTo.WORKING_CAPITAL_LOAN, ChargeTimeType.SPECIFIED_DUE_DATE),
                "chargeCalculationType.flat");
        assertThat(underTest.retrieveCalculationTypes(ChargeAppliesTo.WORKING_CAPITAL_LOAN, ChargeTimeType.DISBURSEMENT)).isEmpty();
        assertCodes(() -> underTest.retrieveCollectionTimeTypes(ChargeAppliesTo.WORKING_CAPITAL_LOAN), "chargeTimeType.specifiedDueDate");
        assertCodes(() -> underTest.retrievePaymentModes(ChargeAppliesTo.WORKING_CAPITAL_LOAN), ChargePaymentMode.REGULAR.getCode());
    }

    @Test
    void nonWorkingCapitalOverloadsFallBackToGenericLists() {
        assertThat(underTest.retrieveCalculationTypes(ChargeAppliesTo.LOAN, ChargeTimeType.DISBURSEMENT))
                .hasSameSizeAs(underTest.retrieveCalculationTypes());
        assertThat(underTest.retrieveCollectionTimeTypes(ChargeAppliesTo.LOAN)).hasSameSizeAs(underTest.retrieveCollectionTimeTypes());
        assertThat(underTest.retrievePaymentModes(ChargeAppliesTo.LOAN)).hasSameSizeAs(underTest.retrievePaymentModes());
    }

    private static void assertCodes(Supplier<List<org.apache.fineract.infrastructure.core.data.EnumOptionData>> source, String... codes) {
        assertThat(source.get()).extracting("code").containsExactly(codes);
    }
}
