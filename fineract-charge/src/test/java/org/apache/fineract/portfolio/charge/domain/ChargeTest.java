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

import static org.apache.fineract.portfolio.charge.ChargeTestSupport.command;
import static org.apache.fineract.portfolio.charge.ChargeTestSupport.validClientCharge;
import static org.apache.fineract.portfolio.charge.ChargeTestSupport.validLoanCharge;
import static org.apache.fineract.portfolio.charge.ChargeTestSupport.validSavingsCharge;
import static org.apache.fineract.portfolio.charge.ChargeTestSupport.validShareCharge;
import static org.apache.fineract.portfolio.charge.ChargeTestSupport.validWorkingCapitalLoanCharge;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.MonthDay;
import java.util.Map;
import org.apache.fineract.accounting.glaccount.domain.GLAccount;
import org.apache.fineract.infrastructure.core.domain.FineractPlatformTenant;
import org.apache.fineract.infrastructure.core.exception.PlatformApiDataValidationException;
import org.apache.fineract.infrastructure.core.service.ThreadLocalContextUtil;
import org.apache.fineract.portfolio.charge.data.ChargeData;
import org.apache.fineract.portfolio.charge.exception.ChargeDueAtDisbursementCannotBePenaltyException;
import org.apache.fineract.portfolio.charge.exception.ChargeMustBePenaltyException;
import org.apache.fineract.portfolio.charge.exception.ChargeParameterUpdateNotSupportedException;
import org.apache.fineract.portfolio.common.domain.PeriodFrequencyType;
import org.apache.fineract.portfolio.paymenttype.domain.PaymentType;
import org.apache.fineract.portfolio.tax.domain.TaxGroup;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

class ChargeTest {

    @BeforeEach
    void setTenant() {
        ThreadLocalContextUtil.setTenant(new FineractPlatformTenant(1L, "default", "Default", "Asia/Kolkata", null));
    }

    @AfterEach
    void resetTenant() {
        ThreadLocalContextUtil.reset();
    }

    @Test
    void fromJsonMapsTargetsAndDefaultsWorkingCapitalPaymentMode() {
        Charge loan = Charge.fromJson(command(validLoanCharge()), null, null, null);
        assertThat(loan.isLoanCharge()).isTrue();
        assertThat(loan.isDisbursementCharge()).isTrue();
        assertThat(loan.getAmount()).isEqualByComparingTo("25");
        assertThat(loan.getCurrencyCode()).isEqualTo("USD");

        Charge savings = Charge.fromJson(command(validSavingsCharge()), null, null, null);
        assertThat(savings.isSavingsCharge()).isTrue();

        Map<String, Object> clientValues = validLoanCharge();
        clientValues.put("chargeAppliesTo", 3);
        clientValues.put("chargeTimeType", 2);
        clientValues.remove("chargePaymentMode");
        Charge client = Charge.fromJson(command(clientValues), null, null, null);
        assertThat(client.isClientCharge()).isTrue();

        Map<String, Object> sharesValues = validLoanCharge();
        sharesValues.put("chargeAppliesTo", 4);
        sharesValues.put("chargeTimeType", 13);
        sharesValues.remove("chargePaymentMode");
        Charge shares = Charge.fromJson(command(sharesValues), null, null, null);
        assertThat(ReflectionTestUtils.getField(shares, "chargeAppliesTo")).isEqualTo(4);

        Map<String, Object> workingCapitalValues = validLoanCharge();
        workingCapitalValues.put("chargeAppliesTo", 5);
        workingCapitalValues.put("chargeTimeType", 2);
        workingCapitalValues.remove("chargePaymentMode");
        Charge workingCapital = Charge.fromJson(command(workingCapitalValues), null, null, null);
        assertThat(workingCapital.isLoanCharge()).isFalse();
        assertThat(workingCapital.getChargePaymentMode()).isEqualTo(0);
    }

    @Test
    void fromJsonMapsMonthDaysFreeWithdrawalPaymentTypeAndPercentageCaps() {
        Map<String, Object> values = validSavingsCharge();
        values.put("chargeTimeType", ChargeTimeType.MONTHLY_FEE.getValue());
        values.put("feeOnMonthDay", "15 Jan");
        values.put("monthDayFormat", "dd MMM");
        values.put("feeInterval", 2);
        values.put("feeFrequency", 2);
        values.put("enableFreeWithdrawalCharge", true);
        values.put("freeWithdrawalFrequency", 3);
        values.put("restartCountFrequency", 4);
        values.put("countFrequencyType", 2);
        values.put("enablePaymentType", true);

        PaymentType paymentType = Mockito.mock(PaymentType.class);
        Mockito.when(paymentType.getId()).thenReturn(8L);
        Charge savings = Charge.fromJson(command(values), null, null, paymentType);
        assertThat(savings.getFeeOnMonthDay()).isEqualTo(MonthDay.of(1, 15));
        assertThat(savings.feeInterval()).isEqualTo(2);
        assertThat(savings.feeFrequency()).isEqualTo(2);
        assertThat(savings.isEnableFreeWithdrawal()).isTrue();
        assertThat(savings.getFrequencyFreeWithdrawalCharge()).isEqualTo(3);
        assertThat(savings.isEnablePaymentType()).isTrue();
        assertThat(savings.getPaymentType()).isSameAs(paymentType);

        Map<String, Object> loan = validLoanCharge();
        loan.put("chargeCalculationType", 5);
        loan.put("minCap", BigDecimal.TEN);
        loan.put("maxCap", BigDecimal.valueOf(100));
        Charge percentage = Charge.fromJson(command(loan), null, null, null);
        assertThat(percentage.getMinCap()).isEqualByComparingTo("10");
        assertThat(percentage.getMaxCap()).isEqualByComparingTo("100");
    }

    @Test
    void constructorRejectsInvalidPenaltyAndSavingsCombinations() {
        Map<String, Object> penalty = validLoanCharge();
        penalty.put("penalty", true);
        assertThrows(ChargeDueAtDisbursementCannotBePenaltyException.class, () -> Charge.fromJson(command(penalty), null, null, null));

        Map<String, Object> overdue = validLoanCharge();
        overdue.put("chargeTimeType", ChargeTimeType.OVERDUE_INSTALLMENT.getValue());
        assertThrows(ChargeMustBePenaltyException.class, () -> Charge.fromJson(command(overdue), null, null, null));

        Map<String, Object> invalidTime = validSavingsCharge();
        invalidTime.put("chargeTimeType", ChargeTimeType.DISBURSEMENT.getValue());
        PlatformApiDataValidationException timeException = assertThrows(PlatformApiDataValidationException.class,
                () -> Charge.fromJson(command(invalidTime), null, null, null));
        assertThat(timeException.getErrors()).anySatisfy(error -> assertThat(error.getUserMessageGlobalisationCode())
                .isEqualTo("validation.msg.charges.not.allowed.charge.time.for.savings"));

        Map<String, Object> invalidPercentage = validSavingsCharge();
        invalidPercentage.put("chargeTimeType", ChargeTimeType.SPECIFIED_DUE_DATE.getValue());
        invalidPercentage.put("chargeCalculationType", ChargeCalculationType.PERCENT_OF_AMOUNT.getValue());
        PlatformApiDataValidationException percentageException = assertThrows(PlatformApiDataValidationException.class,
                () -> Charge.fromJson(command(invalidPercentage), null, null, null));
        assertThat(percentageException.getErrors()).anySatisfy(
                error -> assertThat(error.getUserMessageGlobalisationCode()).contains("savings.charge.calculation.type.percentage"));
    }

    @Test
    void updateReportsOnlyChangedValuesAndLocale() {
        Charge charge = Charge.fromJson(command(validLoanCharge()), null, null, null);
        Map<String, Object> changes = charge.update(command(Map.of("amount", 40, "locale", "en")));
        assertThat(changes).containsEntry("amount", new BigDecimal("40")).containsEntry("locale", "en").hasSize(2);
        assertThat(charge.getAmount()).isEqualByComparingTo("40");
        assertThat(charge.update(command(Map.of()))).isEmpty();
    }

    @Test
    void updateRejectsUnsupportedTargetAndTaxGroupChanges() {
        Charge charge = Charge.fromJson(command(validLoanCharge()), null, null, null);
        Map<String, Object> targetChange = validLoanCharge();
        targetChange.put("chargeAppliesTo", 2);
        assertThrows(ChargeParameterUpdateNotSupportedException.class, () -> charge.update(command(targetChange)));

        TaxGroup taxGroup = Mockito.mock(TaxGroup.class);
        Mockito.when(taxGroup.getId()).thenReturn(4L);
        ReflectionTestUtils.setField(charge, "taxGroup", taxGroup);
        PlatformApiDataValidationException exception = assertThrows(PlatformApiDataValidationException.class,
                () -> charge.update(command(Map.of("taxGroupId", 8, "locale", "en"))));
        assertThat(exception.getErrors().get(0).getUserMessageGlobalisationCode())
                .isEqualTo("validation.msg.charges.taxGroupId.modification.not.supported");
    }

    @Test
    void deletePrefixesNameAndToDataMapsOptionalAssociations() {
        GLAccount account = Mockito.mock(GLAccount.class);
        Mockito.when(account.getId()).thenReturn(10L);
        Mockito.when(account.getName()).thenReturn("Income");
        Mockito.when(account.getGlCode()).thenReturn("4000");
        TaxGroup taxGroup = Mockito.mock(TaxGroup.class);
        Mockito.when(taxGroup.getId()).thenReturn(11L);
        Mockito.when(taxGroup.getName()).thenReturn("Tax");
        PaymentType paymentType = Mockito.mock(PaymentType.class);
        Mockito.when(paymentType.getId()).thenReturn(12L);
        Mockito.when(paymentType.getName()).thenReturn("Transfer");

        Map<String, Object> values = validSavingsCharge();
        values.put("chargeTimeType", ChargeTimeType.MONTHLY_FEE.getValue());
        values.put("feeOnMonthDay", "15 Jan");
        values.put("monthDayFormat", "dd MMM");
        values.put("feeFrequency", PeriodFrequencyType.MONTHS.getValue());
        values.put("feeInterval", 1);
        values.put("enablePaymentType", true);
        Charge charge = Charge.fromJson(command(values), account, taxGroup, paymentType);
        ChargeData data = charge.toData();
        assertThat(data.getIncomeOrLiabilityAccount().getId()).isEqualTo(10L);
        assertThat(data.getTaxGroup().getId()).isEqualTo(11L);
        assertThat(data.getPaymentTypeOptions().getId()).isEqualTo(12L);
        assertThat(data.getFeeFrequency().getCode()).isEqualTo("periodFrequencyType.months");
        assertThat(data.getFeeOnMonthDay()).isEqualTo(MonthDay.of(1, 15));

        ReflectionTestUtils.setField(charge, "id", 33L);
        charge.delete();
        assertThat(charge.isDeleted()).isTrue();
        assertThat(charge.toData().getName()).startsWith("33_");
    }

    @Test
    void predicatesAndEqualityReflectChargeState() {
        Charge first = Charge.fromJson(command(validLoanCharge()), null, null, null);
        Charge equal = Charge.fromJson(command(validLoanCharge()), null, null, null);
        assertThat(first).isEqualTo(first).isEqualTo(equal);
        assertThat(first.hashCode()).isEqualTo(equal.hashCode());
        assertThat(first).isNotEqualTo("charge");
        assertThat(first.isMonthlyFee()).isFalse();
        assertThat(first.isAnnualFee()).isFalse();
        assertThat(first.isOverdueInstallment()).isFalse();
        assertThat(first.isDisbursementCharge()).isTrue();
        assertThat(first.isPercentageOfApprovedAmount()).isFalse();

        Map<String, Object> changed = validLoanCharge();
        changed.put("name", "Other");
        assertThat(first).isNotEqualTo(Charge.fromJson(command(changed), null, null, null));
    }

    @Test
    void updateReportsLoanFieldChangesAndLocaleEntries() {
        Map<String, Object> values = validLoanCharge();
        values.put("chargeCalculationType", ChargeCalculationType.PERCENT_OF_AMOUNT.getValue());
        values.put("feeOnMonthDay", "15 Jan");
        values.put("monthDayFormat", "dd MMM");
        values.put("feeInterval", 1);
        values.put("feeFrequency", 2);
        Charge charge = Charge.fromJson(command(values), null, null, null);

        Map<String, Object> update = Map.ofEntries(Map.entry("chargeTimeType", ChargeTimeType.INSTALMENT_FEE.getValue()),
                Map.entry("feeInterval", 2), Map.entry("feeFrequency", 3), Map.entry("penalty", true), Map.entry("active", false),
                Map.entry("minCap", BigDecimal.TEN), Map.entry("maxCap", BigDecimal.valueOf(90)), Map.entry("chargePaymentMode", 1),
                Map.entry("freeWithdrawalFrequency", 3), Map.entry("restartCountFrequency", 4), Map.entry("countFrequencyType", 3),
                Map.entry("enableFreeWithdrawalCharge", true), Map.entry("enablePaymentType", true), Map.entry("paymentTypeId", 8),
                Map.entry("incomeAccountId", 12), Map.entry("locale", "en"));

        Map<String, Object> changes = charge.update(command(update));

        assertThat(changes).containsEntry("chargeTimeType", ChargeTimeType.INSTALMENT_FEE.getValue()).containsEntry("feeInterval", 2)
                .containsEntry("feeFrequency", 3).containsEntry("penalty", true).containsEntry("active", false)
                .containsEntry("minCap", BigDecimal.TEN).containsEntry("maxCap", BigDecimal.valueOf(90))
                .containsEntry("chargePaymentMode", 1).containsEntry("freeWithdrawalFrequency", 3).containsEntry("restartCountFrequency", 4)
                .containsEntry("countFrequencyType", 3).containsEntry("enableFreeWithdrawalCharge", true)
                .containsEntry("enablePaymentType", true).containsEntry("paymentTypeId", 8L).containsEntry("incomeAccountId", 12L)
                .containsEntry("locale", "en");
        assertThat(charge.isPenalty()).isTrue();
        assertThat(charge.isActive()).isFalse();
        assertThat(charge.isPercentageOfApprovedAmount()).isTrue();
    }

    @Test
    void updateRejectsFeeFrequencyWithoutAnInterval() {
        Charge charge = Charge.fromJson(command(validLoanCharge()), null, null, null);

        PlatformApiDataValidationException exception = assertThrows(PlatformApiDataValidationException.class,
                () -> charge.update(command(Map.of("feeFrequency", 2, "locale", "en"))));

        assertThat(exception.getErrors()).anySatisfy(error -> assertThat(error.getUserMessageGlobalisationCode())
                .isEqualTo("validation.msg.charges.feeInterval.cannot.be.blank"));
    }

    @Test
    void updateValidatesSavingsMonthlyAndDisallowedTimes() {
        Map<String, Object> monthlyValues = validSavingsCharge();
        monthlyValues.put("chargeTimeType", ChargeTimeType.ANNUAL_FEE.getValue());
        monthlyValues.put("feeOnMonthDay", "15 Jan");
        monthlyValues.put("monthDayFormat", "dd MMM");
        monthlyValues.put("feeInterval", 1);
        Charge monthly = Charge.fromJson(command(monthlyValues), null, null, null);
        Map<String, Object> monthlyUpdate = Map.of("chargeTimeType", ChargeTimeType.MONTHLY_FEE.getValue(), "feeOnMonthDay", "20 Feb",
                "monthDayFormat", "dd MMM", "feeInterval", 2, "locale", "en");
        Map<String, Object> changes = monthly.update(command(monthlyUpdate));
        assertThat(changes).containsEntry("chargeTimeType", ChargeTimeType.MONTHLY_FEE.getValue()).containsEntry("feeOnMonthDay", "20 Feb")
                .containsEntry("feeInterval", 2);

        Charge invalid = Charge.fromJson(command(validSavingsCharge()), null, null, null);
        PlatformApiDataValidationException exception = assertThrows(PlatformApiDataValidationException.class,
                () -> invalid.update(command(Map.of("chargeTimeType", ChargeTimeType.DISBURSEMENT.getValue(), "locale", "en"))));
        assertThat(exception.getErrors()).anySatisfy(error -> assertThat(error.getUserMessageGlobalisationCode())
                .isEqualTo("validation.msg.charges.not.allowed.charge.time.for.savings"));
    }

    @Test
    void updateValidatesLoanClientAndWorkingCapitalTimeBranches() {
        Charge loan = Charge.fromJson(command(validLoanCharge()), null, null, null);
        PlatformApiDataValidationException loanException = assertThrows(PlatformApiDataValidationException.class,
                () -> loan.update(command(Map.of("chargeTimeType", ChargeTimeType.WITHDRAWAL_FEE.getValue(), "locale", "en"))));
        assertThat(loanException.getErrors()).anySatisfy(error -> assertThat(error.getUserMessageGlobalisationCode())
                .isEqualTo("validation.msg.charges.not.allowed.charge.time.for.loan"));

        Charge client = Charge.fromJson(command(validClientCharge()), null, null, null);
        PlatformApiDataValidationException clientException = assertThrows(PlatformApiDataValidationException.class,
                () -> client.update(command(Map.of("chargeTimeType", ChargeTimeType.SAVINGS_ACTIVATION.getValue(), "locale", "en"))));
        assertThat(clientException.getErrors()).anySatisfy(error -> assertThat(error.getUserMessageGlobalisationCode())
                .isEqualTo("validation.msg.charges.not.allowed.charge.time.for.client"));

        Map<String, Object> workingCapitalValues = validWorkingCapitalLoanCharge();
        workingCapitalValues.put("chargeTimeType", ChargeTimeType.DISBURSEMENT.getValue());
        Charge workingCapital = Charge.fromJson(command(workingCapitalValues), null, null, null);
        assertThat(workingCapital.update(command(Map.of("chargeTimeType", ChargeTimeType.SPECIFIED_DUE_DATE.getValue(), "locale", "en"))))
                .containsEntry("chargeTimeType", ChargeTimeType.SPECIFIED_DUE_DATE.getValue());
    }

    @Test
    void updatePenaltyRulesRaiseTheirDomainExceptions() {
        Charge disbursement = Charge.fromJson(command(validLoanCharge()), null, null, null);
        assertThrows(ChargeDueAtDisbursementCannotBePenaltyException.class,
                () -> disbursement.update(command(Map.of("penalty", true, "locale", "en"))));

        Map<String, Object> overdueValues = validLoanCharge();
        overdueValues.put("chargeTimeType", ChargeTimeType.OVERDUE_INSTALLMENT.getValue());
        overdueValues.put("penalty", true);
        Charge overdue = Charge.fromJson(command(overdueValues), null, null, null);
        assertThrows(ChargeMustBePenaltyException.class, () -> overdue.update(command(Map.of("penalty", false, "locale", "en"))));
    }

    @Test
    void toDataAndPredicatesCoverClientAndSharesCharges() {
        Map<String, Object> clientValues = validClientCharge();
        clientValues.put("chargePaymentMode", 0);
        Charge client = Charge.fromJson(command(clientValues), null, null, null);
        assertThat(client.toData().getChargeAppliesTo().getId()).isEqualTo(3L);
        assertThat(client.isClientCharge()).isTrue();
        assertThat(client.isAllowedClientChargeTime()).isTrue();
        assertThat(client.isAllowedClientChargeCalculationType()).isTrue();

        Map<String, Object> shareValues = validShareCharge();
        shareValues.put("chargePaymentMode", 0);
        Charge shares = Charge.fromJson(command(shareValues), null, null, null);
        assertThat(shares.toData().getChargeAppliesTo().getId()).isEqualTo(4L);
        assertThat(shares.isLoanCharge()).isFalse();
        assertThat(shares.isSavingsCharge()).isFalse();
        assertThat(shares.isClientCharge()).isFalse();
    }
}
