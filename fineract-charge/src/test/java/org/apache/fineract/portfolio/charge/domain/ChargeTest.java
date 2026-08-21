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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.google.gson.JsonObject;
import java.math.BigDecimal;
import java.time.MonthDay;
import java.util.Map;
import org.apache.fineract.accounting.glaccount.domain.GLAccount;
import org.apache.fineract.infrastructure.core.api.JsonCommand;
import org.apache.fineract.infrastructure.core.data.ApiParameterError;
import org.apache.fineract.infrastructure.core.domain.FineractPlatformTenant;
import org.apache.fineract.infrastructure.core.exception.PlatformApiDataValidationException;
import org.apache.fineract.infrastructure.core.serialization.FromJsonHelper;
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

class ChargeTest {

    private final FromJsonHelper fromJsonHelper = new FromJsonHelper();

    private FineractPlatformTenant originalTenant;

    @BeforeEach
    void setUp() {
        originalTenant = ThreadLocalContextUtil.getTenant();
        ThreadLocalContextUtil.setTenant(new FineractPlatformTenant(1L, "default", "Default", "Asia/Kolkata", null));
    }

    @AfterEach
    void tearDown() {
        ThreadLocalContextUtil.setTenant(originalTenant);
    }

    private JsonCommand command(final JsonObject json) {
        return JsonCommand.fromJsonElement(null, json, fromJsonHelper);
    }

    private static JsonObject chargeJson(final ChargeAppliesTo appliesTo, final ChargeTimeType timeType,
            final ChargeCalculationType calculationType) {
        final JsonObject json = new JsonObject();
        json.addProperty("locale", "en");
        json.addProperty("name", "Processing fee");
        json.addProperty("currencyCode", "USD");
        json.addProperty("amount", "100.5");
        json.addProperty("chargeAppliesTo", appliesTo.getValue());
        json.addProperty("chargeTimeType", timeType.getValue());
        json.addProperty("chargeCalculationType", calculationType.getValue());
        json.addProperty("chargePaymentMode", 0);
        json.addProperty("penalty", false);
        json.addProperty("active", true);
        return json;
    }

    private Charge charge(final JsonObject json) {
        return Charge.fromJson(command(json), null, null, null);
    }

    private Charge flatLoanDisbursementCharge() {
        return charge(chargeJson(ChargeAppliesTo.LOAN, ChargeTimeType.DISBURSEMENT, ChargeCalculationType.FLAT));
    }

    @Test
    void fromJsonMapsEveryChargeAttribute() {
        final Charge charge = flatLoanDisbursementCharge();

        assertThat(charge.getName()).isEqualTo("Processing fee");
        assertThat(charge.getAmount()).isEqualByComparingTo(new BigDecimal("100.5"));
        assertThat(charge.getCurrencyCode()).isEqualTo("USD");
        assertThat(charge.getChargeTimeType()).isEqualTo(ChargeTimeType.DISBURSEMENT.getValue());
        assertThat(charge.getChargeCalculation()).isEqualTo(ChargeCalculationType.FLAT.getValue());
        assertThat(charge.getChargePaymentMode()).isEqualTo(ChargePaymentMode.REGULAR.getValue());
        assertThat(charge.isLoanCharge()).isTrue();
        assertThat(charge.isSavingsCharge()).isFalse();
        assertThat(charge.isActive()).isTrue();
        assertThat(charge.isPenalty()).isFalse();
        assertThat(charge.isDeleted()).isFalse();
        assertThat(charge.isDisbursementCharge()).isTrue();
    }

    @Test
    void workingCapitalLoanChargeDefaultsToRegularPaymentMode() {
        final JsonObject json = chargeJson(ChargeAppliesTo.WORKING_CAPITAL_LOAN, ChargeTimeType.SPECIFIED_DUE_DATE,
                ChargeCalculationType.FLAT);
        json.remove("chargePaymentMode");

        assertThat(charge(json).getChargePaymentMode()).isEqualTo(ChargePaymentMode.REGULAR.getValue());
    }

    @Test
    void capsAreOnlyStoredForPercentageBasedCharges() {
        final JsonObject percentage = chargeJson(ChargeAppliesTo.LOAN, ChargeTimeType.SPECIFIED_DUE_DATE,
                ChargeCalculationType.PERCENT_OF_AMOUNT);
        percentage.addProperty("minCap", "10");
        percentage.addProperty("maxCap", "500");
        final Charge percentageCharge = charge(percentage);
        assertThat(percentageCharge.getMinCap()).isEqualByComparingTo("10");
        assertThat(percentageCharge.getMaxCap()).isEqualByComparingTo("500");

        final JsonObject flat = chargeJson(ChargeAppliesTo.LOAN, ChargeTimeType.SPECIFIED_DUE_DATE, ChargeCalculationType.FLAT);
        flat.addProperty("minCap", "10");
        flat.addProperty("maxCap", "500");
        final Charge flatCharge = charge(flat);
        assertThat(flatCharge.getMinCap()).isNull();
        assertThat(flatCharge.getMaxCap()).isNull();
    }

    @Test
    void monthlySavingsChargeStoresTheFeeOnMonthDay() {
        final JsonObject json = chargeJson(ChargeAppliesTo.SAVINGS, ChargeTimeType.MONTHLY_FEE, ChargeCalculationType.FLAT);
        json.addProperty("monthDayFormat", "dd MMMM");
        json.addProperty("feeOnMonthDay", "04 March");
        json.addProperty("feeInterval", 3);

        final Charge charge = charge(json);

        assertThat(charge.isMonthlyFee()).isTrue();
        assertThat(charge.getFeeOnMonthDay()).isEqualTo(MonthDay.of(3, 4));
        assertThat(charge.feeInterval()).isEqualTo(3);
    }

    @Test
    void penaltyIsNotAllowedForDisbursementCharges() {
        final JsonObject json = chargeJson(ChargeAppliesTo.LOAN, ChargeTimeType.DISBURSEMENT, ChargeCalculationType.FLAT);
        json.addProperty("penalty", true);

        assertThatThrownBy(() -> charge(json)).isInstanceOf(ChargeDueAtDisbursementCannotBePenaltyException.class);

        final JsonObject tranche = chargeJson(ChargeAppliesTo.LOAN, ChargeTimeType.TRANCHE_DISBURSEMENT, ChargeCalculationType.FLAT);
        tranche.addProperty("penalty", true);
        assertThatThrownBy(() -> charge(tranche)).isInstanceOf(ChargeDueAtDisbursementCannotBePenaltyException.class);
    }

    @Test
    void overdueInstallmentChargesMustBePenalties() {
        final JsonObject json = chargeJson(ChargeAppliesTo.LOAN, ChargeTimeType.OVERDUE_INSTALLMENT, ChargeCalculationType.FLAT);

        assertThatThrownBy(() -> charge(json)).isInstanceOf(ChargeMustBePenaltyException.class);

        json.addProperty("penalty", true);
        assertThat(charge(json).isPenalty()).isTrue();
    }

    @Test
    void loanChargeRejectsSavingsOnlyChargeTimes() {
        final JsonObject json = chargeJson(ChargeAppliesTo.LOAN, ChargeTimeType.WITHDRAWAL_FEE, ChargeCalculationType.FLAT);

        assertThat(validationErrorCodes(json)).contains("validation.msg.charges.not.allowed.charge.time.for.loan");
    }

    @Test
    void savingsChargeRejectsLoanOnlyChargeTimes() {
        final JsonObject json = chargeJson(ChargeAppliesTo.SAVINGS, ChargeTimeType.DISBURSEMENT, ChargeCalculationType.FLAT);

        assertThat(validationErrorCodes(json)).contains("validation.msg.charges.not.allowed.charge.time.for.savings");
    }

    @Test
    void savingsChargeRejectsCalculationTypesThatAreNotFlatOrPercentOfAmount() {
        final JsonObject json = chargeJson(ChargeAppliesTo.SAVINGS, ChargeTimeType.WITHDRAWAL_FEE,
                ChargeCalculationType.PERCENT_OF_INTEREST);

        assertThat(validationErrorCodes(json)).contains("validation.msg.charges.not.allowed.charge.calculation.type.for.savings");
    }

    @Test
    void percentageBasedSavingsChargeIsOnlyAllowedForWithdrawalOrNoActivityFees() {
        final JsonObject specifiedDueDate = chargeJson(ChargeAppliesTo.SAVINGS, ChargeTimeType.SPECIFIED_DUE_DATE,
                ChargeCalculationType.PERCENT_OF_AMOUNT);
        assertThat(validationErrorCodes(specifiedDueDate))
                .contains("validation.msg.charges.savings.charge.calculation.type.percentage.allowed.only.for.withdrawal.or.NoActivity");

        final JsonObject withdrawalFee = chargeJson(ChargeAppliesTo.SAVINGS, ChargeTimeType.WITHDRAWAL_FEE,
                ChargeCalculationType.PERCENT_OF_AMOUNT);
        assertThat(charge(withdrawalFee).isPercentageOfApprovedAmount()).isTrue();

        final JsonObject noActivityFee = chargeJson(ChargeAppliesTo.SAVINGS, ChargeTimeType.SAVINGS_NOACTIVITY_FEE,
                ChargeCalculationType.PERCENT_OF_AMOUNT);
        assertThat(charge(noActivityFee).isPercentageOfApprovedAmount()).isTrue();
    }

    @Test
    void updateReturnsOnlyTheAttributesThatActuallyChanged() {
        final Charge charge = flatLoanDisbursementCharge();

        final JsonObject update = new JsonObject();
        update.addProperty("locale", "en");
        update.addProperty("name", "Processing fee");
        update.addProperty("currencyCode", "EUR");
        update.addProperty("amount", "250");

        final Map<String, Object> changes = charge.update(command(update));

        assertThat(changes).containsOnlyKeys("currencyCode", "amount", "locale");
        assertThat(changes).containsEntry("currencyCode", "EUR").containsEntry("locale", "en");
        assertThat((BigDecimal) changes.get("amount")).isEqualByComparingTo("250");
        assertThat(charge.getCurrencyCode()).isEqualTo("EUR");
        assertThat(charge.getAmount()).isEqualByComparingTo("250");
        assertThat(charge.getName()).isEqualTo("Processing fee");
    }

    @Test
    void updateWithoutAnyChangedAttributeIsANoOp() {
        final Charge charge = flatLoanDisbursementCharge();

        final JsonObject update = new JsonObject();
        update.addProperty("locale", "en");

        assertThat(charge.update(command(update))).isEmpty();
    }

    @Test
    void updateOfChargeAppliesToIsNotSupported() {
        final Charge charge = flatLoanDisbursementCharge();

        final JsonObject update = new JsonObject();
        update.addProperty("locale", "en");
        update.addProperty("chargeAppliesTo", ChargeAppliesTo.SAVINGS.getValue());

        assertThatThrownBy(() -> charge.update(command(update))).isInstanceOf(ChargeParameterUpdateNotSupportedException.class);
    }

    @Test
    void updateCannotTurnADisbursementChargeIntoAPenalty() {
        final Charge charge = flatLoanDisbursementCharge();

        final JsonObject update = new JsonObject();
        update.addProperty("locale", "en");
        update.addProperty("penalty", true);

        assertThatThrownBy(() -> charge.update(command(update))).isInstanceOf(ChargeDueAtDisbursementCannotBePenaltyException.class);
    }

    @Test
    void updateCannotTurnAnOverdueInstallmentChargeIntoANonPenalty() {
        final JsonObject json = chargeJson(ChargeAppliesTo.LOAN, ChargeTimeType.OVERDUE_INSTALLMENT, ChargeCalculationType.FLAT);
        json.addProperty("penalty", true);
        final Charge charge = charge(json);

        final JsonObject update = new JsonObject();
        update.addProperty("locale", "en");
        update.addProperty("penalty", false);

        assertThatThrownBy(() -> charge.update(command(update))).isInstanceOf(ChargeMustBePenaltyException.class);
    }

    @Test
    void updateRevalidatesTheChargeTimeAgainstTheProductType() {
        final Charge charge = charge(chargeJson(ChargeAppliesTo.SAVINGS, ChargeTimeType.WITHDRAWAL_FEE, ChargeCalculationType.FLAT));

        final JsonObject update = new JsonObject();
        update.addProperty("locale", "en");
        update.addProperty("chargeTimeType", ChargeTimeType.DISBURSEMENT.getValue());

        final PlatformApiDataValidationException exception = assertThrows(PlatformApiDataValidationException.class,
                () -> charge.update(command(update)));
        assertThat(errorCodes(exception)).contains("validation.msg.charges.not.allowed.charge.time.for.savings");
    }

    @Test
    void updateToMonthlyFeeRequiresMonthDayAndInterval() {
        final Charge charge = charge(chargeJson(ChargeAppliesTo.SAVINGS, ChargeTimeType.WITHDRAWAL_FEE, ChargeCalculationType.FLAT));

        final JsonObject update = new JsonObject();
        update.addProperty("locale", "en");
        update.addProperty("chargeTimeType", ChargeTimeType.MONTHLY_FEE.getValue());

        final PlatformApiDataValidationException exception = assertThrows(PlatformApiDataValidationException.class,
                () -> charge.update(command(update)));
        assertThat(exception.getErrors().stream().map(ApiParameterError::getParameterName).toList()).contains("feeOnMonthDay",
                "feeInterval");
    }

    @Test
    void updateAppliesTheNewPaymentModeForLoanCharges() {
        final Charge charge = flatLoanDisbursementCharge();

        final JsonObject update = new JsonObject();
        update.addProperty("locale", "en");
        update.addProperty("chargePaymentMode", ChargePaymentMode.ACCOUNT_TRANSFER.getValue());

        assertThat(charge.update(command(update))).containsEntry("chargePaymentMode", ChargePaymentMode.ACCOUNT_TRANSFER.getValue());
        assertThat(charge.getChargePaymentMode()).isEqualTo(ChargePaymentMode.ACCOUNT_TRANSFER.getValue());
    }

    @Test
    void updateRequiresAFeeIntervalWheneverAFeeFrequencyIsSet() {
        final Charge charge = flatLoanDisbursementCharge();

        final JsonObject update = new JsonObject();
        update.addProperty("locale", "en");
        update.addProperty("feeFrequency", 2);

        final PlatformApiDataValidationException exception = assertThrows(PlatformApiDataValidationException.class,
                () -> charge.update(command(update)));
        assertThat(exception.getErrors().stream().map(ApiParameterError::getParameterName).toList()).contains("feeInterval");
    }

    @Test
    void updateKeepsCapsOnlyForPercentOfAmountCharges() {
        final Charge percentageCharge = charge(
                chargeJson(ChargeAppliesTo.LOAN, ChargeTimeType.SPECIFIED_DUE_DATE, ChargeCalculationType.PERCENT_OF_AMOUNT));

        final JsonObject update = new JsonObject();
        update.addProperty("locale", "en");
        update.addProperty("minCap", "25");
        update.addProperty("maxCap", "750");

        assertThat(percentageCharge.update(command(update))).containsKeys("minCap", "maxCap");
        assertThat(percentageCharge.getMinCap()).isEqualByComparingTo("25");

        final Charge flatCharge = flatLoanDisbursementCharge();
        assertThat(flatCharge.update(command(update))).doesNotContainKeys("minCap", "maxCap");
        assertThat(flatCharge.getMinCap()).isNull();
    }

    @Test
    void deleteIsASoftDeleteThatKeepsTheNameUnique() {
        final Charge charge = flatLoanDisbursementCharge();
        charge.setId(7L);

        charge.delete();

        assertThat(charge.isDeleted()).isTrue();
        assertThat(charge.getName()).isEqualTo("7_Processing fee");
    }

    @Test
    void toDataExposesTheEnumeratedValuesAndCurrency() {
        final JsonObject json = chargeJson(ChargeAppliesTo.SAVINGS, ChargeTimeType.MONTHLY_FEE, ChargeCalculationType.FLAT);
        json.addProperty("monthDayFormat", "dd MMMM");
        json.addProperty("feeOnMonthDay", "04 March");
        json.addProperty("feeInterval", 1);
        json.addProperty("feeFrequency", 2);
        final Charge charge = charge(json);
        charge.setId(11L);

        final ChargeData data = charge.toData();

        assertThat(data.getId()).isEqualTo(11L);
        assertThat(data.getName()).isEqualTo("Processing fee");
        assertThat(data.getAmount()).isEqualByComparingTo("100.5");
        assertThat(data.getCurrency().getCode()).isEqualTo("USD");
        assertThat(data.getChargeAppliesTo().getId()).isEqualTo(ChargeAppliesTo.SAVINGS.getValue().longValue());
        assertThat(data.getChargeTimeType().getId()).isEqualTo(ChargeTimeType.MONTHLY_FEE.getValue().longValue());
        assertThat(data.getChargeCalculationType().getId()).isEqualTo(ChargeCalculationType.FLAT.getValue().longValue());
        assertThat(data.getChargePaymentMode().getId()).isEqualTo(ChargePaymentMode.REGULAR.getValue().longValue());
        assertThat(data.getFeeOnMonthDay()).isEqualTo(MonthDay.of(3, 4));
        assertThat(data.getFeeFrequency().getValue()).isEqualTo("Monthly");
        assertThat(data.isActive()).isTrue();
        assertThat(data.isPenalty()).isFalse();
        assertThat(data.getIncomeOrLiabilityAccount()).isNull();
        assertThat(data.getTaxGroup()).isNull();
    }

    @Test
    void toDataIncludesTheLinkedAccountTaxGroupAndPaymentType() {
        final GLAccount account = mock(GLAccount.class);
        when(account.getId()).thenReturn(3L);
        when(account.getName()).thenReturn("Fee income");
        when(account.getGlCode()).thenReturn("4001");
        final TaxGroup taxGroup = mock(TaxGroup.class);
        when(taxGroup.getId()).thenReturn(5L);
        when(taxGroup.getName()).thenReturn("VAT");
        final PaymentType paymentType = mock(PaymentType.class);
        when(paymentType.getId()).thenReturn(9L);
        when(paymentType.getName()).thenReturn("Cash");

        final JsonObject json = chargeJson(ChargeAppliesTo.SAVINGS, ChargeTimeType.WITHDRAWAL_FEE, ChargeCalculationType.FLAT);
        json.addProperty("enablePaymentType", true);
        final Charge charge = Charge.fromJson(command(json), account, taxGroup, paymentType);

        final ChargeData data = charge.toData();

        assertThat(charge.isEnablePaymentType()).isTrue();
        assertThat(charge.getIncomeAccountId()).isEqualTo(3L);
        assertThat(data.getIncomeOrLiabilityAccount().getName()).isEqualTo("Fee income");
        assertThat(data.getTaxGroup().getName()).isEqualTo("VAT");
        assertThat(data.getPaymentTypeOptions().getName()).isEqualTo("Cash");
        assertThat(data.getFeeOnMonthDay()).isNull();
        assertThat(data.getFeeFrequency()).isNull();
    }

    @Test
    void savingsChargeStoresTheFreeWithdrawalConfiguration() {
        final JsonObject json = chargeJson(ChargeAppliesTo.SAVINGS, ChargeTimeType.WITHDRAWAL_FEE, ChargeCalculationType.FLAT);
        json.addProperty("enableFreeWithdrawalCharge", true);
        json.addProperty("freeWithdrawalFrequency", 2);
        json.addProperty("restartCountFrequency", 4);
        json.addProperty("countFrequencyType", PeriodFrequencyType.MONTHS.getValue());

        final Charge charge = charge(json);

        assertThat(charge.isEnableFreeWithdrawal()).isTrue();
        assertThat(charge.getFrequencyFreeWithdrawalCharge()).isEqualTo(2);
        assertThat(charge.getRestartFrequency()).isEqualTo(4);
        assertThat(charge.getRestartFrequencyEnum()).isEqualTo(PeriodFrequencyType.MONTHS.getValue());
    }

    @Test
    void clientChargesOnlySupportFlatCalculation() {
        final JsonObject json = chargeJson(ChargeAppliesTo.CLIENT, ChargeTimeType.SPECIFIED_DUE_DATE, ChargeCalculationType.FLAT);
        final Charge charge = charge(json);
        assertThat(charge.isClientCharge()).isTrue();

        final JsonObject update = new JsonObject();
        update.addProperty("locale", "en");
        update.addProperty("chargeCalculationType", ChargeCalculationType.PERCENT_OF_AMOUNT.getValue());

        final PlatformApiDataValidationException exception = assertThrows(PlatformApiDataValidationException.class,
                () -> charge.update(command(update)));
        assertThat(errorCodes(exception)).contains("validation.msg.charges.not.allowed.charge.calculation.type.for.client");
    }

    @Test
    void equalityIsBasedOnTheChargeDefinitionRatherThanTheIdentifier() {
        final Charge charge = flatLoanDisbursementCharge();
        final Charge sameDefinition = flatLoanDisbursementCharge();
        sameDefinition.setId(99L);

        assertThat(charge).isEqualTo(sameDefinition).hasSameHashCodeAs(sameDefinition);

        final Charge otherDefinition = charge(
                chargeJson(ChargeAppliesTo.LOAN, ChargeTimeType.SPECIFIED_DUE_DATE, ChargeCalculationType.FLAT));
        assertThat(charge).isNotEqualTo(otherDefinition).isNotEqualTo(null);
    }

    private java.util.List<String> validationErrorCodes(final JsonObject json) {
        return errorCodes(assertThrows(PlatformApiDataValidationException.class, () -> charge(json)));
    }

    private static java.util.List<String> errorCodes(final PlatformApiDataValidationException exception) {
        return exception.getErrors().stream().map(ApiParameterError::getUserMessageGlobalisationCode).toList();
    }
}
