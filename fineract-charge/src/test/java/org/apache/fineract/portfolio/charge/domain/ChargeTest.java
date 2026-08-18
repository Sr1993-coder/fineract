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
import static org.apache.fineract.portfolio.charge.ChargeTestSupport.validLoanCharge;
import static org.apache.fineract.portfolio.charge.ChargeTestSupport.validSavingsCharge;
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
}
