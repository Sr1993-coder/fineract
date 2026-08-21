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
package org.apache.fineract.portfolio.charge.serialization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonObject;
import java.util.List;
import org.apache.fineract.infrastructure.core.data.ApiParameterError;
import org.apache.fineract.infrastructure.core.exception.InvalidJsonException;
import org.apache.fineract.infrastructure.core.exception.PlatformApiDataValidationException;
import org.apache.fineract.infrastructure.core.exception.UnsupportedParameterException;
import org.apache.fineract.infrastructure.core.serialization.FromJsonHelper;
import org.apache.fineract.portfolio.charge.domain.ChargeAppliesTo;
import org.apache.fineract.portfolio.charge.domain.ChargeCalculationType;
import org.apache.fineract.portfolio.charge.domain.ChargeTimeType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ChargeDefinitionCommandFromApiJsonDeserializerTest {

    private final ChargeDefinitionCommandFromApiJsonDeserializer deserializer = new ChargeDefinitionCommandFromApiJsonDeserializer(
            new FromJsonHelper());

    private static JsonObject charge(final ChargeAppliesTo appliesTo) {
        final JsonObject json = new JsonObject();
        json.addProperty("locale", "en");
        json.addProperty("name", "Processing fee");
        json.addProperty("currencyCode", "USD");
        json.addProperty("amount", "100.5");
        json.addProperty("chargeAppliesTo", appliesTo.getValue());
        json.addProperty("chargeCalculationType", ChargeCalculationType.FLAT.getValue());
        return json;
    }

    private static JsonObject loanCharge() {
        final JsonObject json = charge(ChargeAppliesTo.LOAN);
        json.addProperty("chargeTimeType", ChargeTimeType.DISBURSEMENT.getValue());
        json.addProperty("chargePaymentMode", 0);
        return json;
    }

    private List<String> createErrorParameters(final JsonObject json) {
        final PlatformApiDataValidationException exception = assertThrows(PlatformApiDataValidationException.class,
                () -> deserializer.validateForCreate(json.toString()));
        return exception.getErrors().stream().map(ApiParameterError::getParameterName).toList();
    }

    private List<String> updateErrorParameters(final JsonObject json) {
        final PlatformApiDataValidationException exception = assertThrows(PlatformApiDataValidationException.class,
                () -> deserializer.validateForUpdate(json.toString()));
        return exception.getErrors().stream().map(ApiParameterError::getParameterName).toList();
    }

    @Test
    void blankJsonIsRejected() {
        assertThatThrownBy(() -> deserializer.validateForCreate("")).isInstanceOf(InvalidJsonException.class);
        assertThatThrownBy(() -> deserializer.validateForUpdate(null)).isInstanceOf(InvalidJsonException.class);
    }

    @Test
    void unknownParametersAreRejected() {
        final JsonObject json = loanCharge();
        json.addProperty("thisIsNotAChargeProperty", 1);

        assertThatThrownBy(() -> deserializer.validateForCreate(json.toString())).isInstanceOf(UnsupportedParameterException.class);
        assertThatThrownBy(() -> deserializer.validateForUpdate(json.toString())).isInstanceOf(UnsupportedParameterException.class);
    }

    @Test
    void minimalLoanChargeIsAccepted() {
        assertThatCode(() -> deserializer.validateForCreate(loanCharge().toString())).doesNotThrowAnyException();
    }

    @Test
    void mandatoryParametersAreReported() {
        final JsonObject json = new JsonObject();
        json.addProperty("locale", "en");

        assertThat(createErrorParameters(json)).contains("chargeAppliesTo", "chargeCalculationType", "name", "currencyCode", "amount");
    }

    @Test
    void unknownChargeAppliesToIsReported() {
        final JsonObject json = charge(ChargeAppliesTo.LOAN);
        json.addProperty("chargeAppliesTo", 42);

        assertThat(createErrorParameters(json)).contains("chargeAppliesTo");
    }

    @Test
    void loanChargeRequiresTimeTypeAndPaymentMode() {
        final JsonObject json = charge(ChargeAppliesTo.LOAN);

        assertThat(createErrorParameters(json)).contains("chargeTimeType", "chargePaymentMode");
    }

    @ParameterizedTest
    @ValueSource(ints = { 3, 4, 5, 6, 7, 10, 11, 13, 14, 15, 16 })
    void loanChargeRejectsNonLoanTimeTypes(final int chargeTimeType) {
        final JsonObject json = loanCharge();
        json.addProperty("chargeTimeType", chargeTimeType);

        assertThat(createErrorParameters(json)).contains("chargeTimeType");
    }

    @Test
    void percentOfDisbursementIsOnlyAllowedForTrancheDisbursement() {
        final JsonObject disbursement = loanCharge();
        disbursement.addProperty("chargeCalculationType", ChargeCalculationType.PERCENT_OF_DISBURSEMENT_AMOUNT.getValue());
        assertThat(createErrorParameters(disbursement)).contains("chargeCalculationType");

        final JsonObject trancheDisbursement = loanCharge();
        trancheDisbursement.addProperty("chargeTimeType", ChargeTimeType.TRANCHE_DISBURSEMENT.getValue());
        trancheDisbursement.addProperty("chargeCalculationType", ChargeCalculationType.PERCENT_OF_DISBURSEMENT_AMOUNT.getValue());
        assertThatCode(() -> deserializer.validateForCreate(trancheDisbursement.toString())).doesNotThrowAnyException();
    }

    @Test
    void feeFrequencyRequiresAFeeInterval() {
        final JsonObject json = loanCharge();
        json.addProperty("feeFrequency", 2);

        assertThat(createErrorParameters(json)).contains("feeInterval");
    }

    @Test
    void monthlySavingsChargeRequiresFeeOnMonthDayAndInterval() {
        final JsonObject json = charge(ChargeAppliesTo.SAVINGS);
        json.addProperty("chargeTimeType", ChargeTimeType.MONTHLY_FEE.getValue());

        assertThat(createErrorParameters(json)).contains("feeOnMonthDay", "feeInterval");
    }

    @Test
    void monthlySavingsChargeIsAcceptedWithMonthDayAndInterval() {
        final JsonObject json = charge(ChargeAppliesTo.SAVINGS);
        json.addProperty("chargeTimeType", ChargeTimeType.MONTHLY_FEE.getValue());
        json.addProperty("monthDayFormat", "dd MMMM");
        json.addProperty("feeOnMonthDay", "04 March");
        json.addProperty("feeInterval", 3);

        assertThatCode(() -> deserializer.validateForCreate(json.toString())).doesNotThrowAnyException();
    }

    @Test
    void annualSavingsChargeRequiresFeeOnMonthDay() {
        final JsonObject json = charge(ChargeAppliesTo.SAVINGS);
        json.addProperty("chargeTimeType", ChargeTimeType.ANNUAL_FEE.getValue());

        assertThat(createErrorParameters(json)).contains("feeOnMonthDay");
    }

    @Test
    void weeklySavingsChargeMustNotCarryAFeeOnMonthDay() {
        final JsonObject json = charge(ChargeAppliesTo.SAVINGS);
        json.addProperty("chargeTimeType", ChargeTimeType.WEEKLY_FEE.getValue());
        json.addProperty("monthDayFormat", "dd MMMM");
        json.addProperty("feeOnMonthDay", "04 March");

        assertThat(createErrorParameters(json)).contains("feeOnMonthDay");
    }

    @Test
    void savingsChargeOnlySupportsFlatAndPercentOfAmount() {
        final JsonObject json = charge(ChargeAppliesTo.SAVINGS);
        json.addProperty("chargeTimeType", ChargeTimeType.WITHDRAWAL_FEE.getValue());
        json.addProperty("chargeCalculationType", ChargeCalculationType.PERCENT_OF_INTEREST.getValue());

        assertThat(createErrorParameters(json)).contains("chargeCalculationType");
    }

    @Test
    void clientChargeOnlySupportsFlatOnSpecifiedDueDate() {
        final JsonObject invalid = charge(ChargeAppliesTo.CLIENT);
        invalid.addProperty("chargeTimeType", ChargeTimeType.WITHDRAWAL_FEE.getValue());
        invalid.addProperty("chargeCalculationType", ChargeCalculationType.PERCENT_OF_AMOUNT.getValue());
        assertThat(createErrorParameters(invalid)).contains("chargeTimeType", "chargeCalculationType");

        final JsonObject valid = charge(ChargeAppliesTo.CLIENT);
        valid.addProperty("chargeTimeType", ChargeTimeType.SPECIFIED_DUE_DATE.getValue());
        assertThatCode(() -> deserializer.validateForCreate(valid.toString())).doesNotThrowAnyException();
    }

    @Test
    void clientChargeValidatesTheLinkedGlAccount() {
        final JsonObject json = charge(ChargeAppliesTo.CLIENT);
        json.addProperty("chargeTimeType", ChargeTimeType.SPECIFIED_DUE_DATE.getValue());
        json.addProperty("incomeAccountId", 0);

        assertThat(createErrorParameters(json)).contains("incomeAccountId");
    }

    @Test
    void shareAccountActivationOnlySupportsFlat() {
        final JsonObject json = charge(ChargeAppliesTo.SHARES);
        json.addProperty("chargeTimeType", ChargeTimeType.SHAREACCOUNT_ACTIVATION.getValue());
        json.addProperty("chargeCalculationType", ChargeCalculationType.PERCENT_OF_AMOUNT.getValue());

        assertThat(createErrorParameters(json)).contains("chargeCalculationType");
    }

    @Test
    void sharePurchaseSupportsPercentOfAmount() {
        final JsonObject json = charge(ChargeAppliesTo.SHARES);
        json.addProperty("chargeTimeType", ChargeTimeType.SHARE_PURCHASE.getValue());
        json.addProperty("chargeCalculationType", ChargeCalculationType.PERCENT_OF_AMOUNT.getValue());

        assertThatCode(() -> deserializer.validateForCreate(json.toString())).doesNotThrowAnyException();
    }

    @Test
    void workingCapitalLoanChargeOnlySupportsFlatOnSpecifiedDueDate() {
        final JsonObject wrongTime = charge(ChargeAppliesTo.WORKING_CAPITAL_LOAN);
        wrongTime.addProperty("chargeTimeType", ChargeTimeType.DISBURSEMENT.getValue());
        assertThat(createErrorParameters(wrongTime)).contains("chargeTimeType", "chargeCalculationType");

        final JsonObject wrongCalculation = charge(ChargeAppliesTo.WORKING_CAPITAL_LOAN);
        wrongCalculation.addProperty("chargeTimeType", ChargeTimeType.SPECIFIED_DUE_DATE.getValue());
        wrongCalculation.addProperty("chargeCalculationType", ChargeCalculationType.PERCENT_OF_AMOUNT.getValue());
        assertThat(createErrorParameters(wrongCalculation)).contains("chargeCalculationType");

        final JsonObject valid = charge(ChargeAppliesTo.WORKING_CAPITAL_LOAN);
        valid.addProperty("chargeTimeType", ChargeTimeType.SPECIFIED_DUE_DATE.getValue());
        assertThatCode(() -> deserializer.validateForCreate(valid.toString())).doesNotThrowAnyException();
    }

    @Test
    void capsAndTaxGroupAreValidatedOnCreate() {
        final JsonObject json = loanCharge();
        json.addProperty("minCap", "-1");
        json.addProperty("maxCap", "0");
        json.addProperty("taxGroupId", 0);

        assertThat(createErrorParameters(json)).contains("minCap", "maxCap", "taxGroupId");
    }

    @Test
    void freeWithdrawalDetailsAreValidatedWhenTheFeatureIsEnabled() {
        final JsonObject json = loanCharge();
        json.addProperty("enableFreeWithdrawalCharge", true);
        json.addProperty("freeWithdrawalFrequency", 0);
        json.addProperty("restartCountFrequency", 0);

        assertThat(createErrorParameters(json)).contains("freeWithdrawalFrequency", "restartCountFrequency");
    }

    @Test
    void paymentTypeIsValidatedWhenTheFeatureIsEnabled() {
        final JsonObject json = loanCharge();
        json.addProperty("enablePaymentType", true);
        json.addProperty("paymentTypeId", 0);

        assertThat(createErrorParameters(json)).contains("paymentTypeId");
    }

    @Test
    void updateAcceptsAPartialPayload() {
        final JsonObject json = new JsonObject();
        json.addProperty("locale", "en");
        json.addProperty("name", "Renamed fee");

        assertThatCode(() -> deserializer.validateForUpdate(json.toString())).doesNotThrowAnyException();
    }

    @Test
    void updateRejectsBlankNameAndNonPositiveAmount() {
        final JsonObject json = new JsonObject();
        json.addProperty("locale", "en");
        json.addProperty("name", "  ");
        json.addProperty("amount", "-5");

        assertThat(updateErrorParameters(json)).contains("name", "amount");
    }

    @Test
    void updateRejectsOutOfRangeEnumValues() {
        final JsonObject json = new JsonObject();
        json.addProperty("locale", "en");
        json.addProperty("chargeAppliesTo", 9);
        json.addProperty("chargeTimeType", 0);
        json.addProperty("chargeCalculationType", 6);
        json.addProperty("chargePaymentMode", 2);
        json.addProperty("feeFrequency", 4);
        json.addProperty("feeInterval", 0);

        assertThat(updateErrorParameters(json)).contains("chargeAppliesTo", "chargeTimeType", "chargeCalculationType", "chargePaymentMode",
                "feeFrequency", "feeInterval");
    }

    @Test
    void updateValidatesTheAccountReferences() {
        final JsonObject json = new JsonObject();
        json.addProperty("locale", "en");
        json.addProperty("incomeAccountId", 0);
        json.addProperty("taxGroupId", 0);

        assertThat(updateErrorParameters(json)).contains("incomeAccountId", "taxGroupId");
    }

    @Test
    void chargeTimeAndCalculationTypeCombinationIsValidatedStandalone() {
        assertThatCode(() -> deserializer.validateChargeTimeNCalculationType(ChargeTimeType.TRANCHE_DISBURSEMENT.getValue(),
                ChargeCalculationType.PERCENT_OF_DISBURSEMENT_AMOUNT.getValue())).doesNotThrowAnyException();

        assertThatThrownBy(() -> deserializer.validateChargeTimeNCalculationType(ChargeTimeType.TRANCHE_DISBURSEMENT.getValue(),
                ChargeCalculationType.PERCENT_OF_AMOUNT.getValue())).isInstanceOf(PlatformApiDataValidationException.class);

        assertThatThrownBy(() -> deserializer.validateChargeTimeNCalculationType(ChargeTimeType.SPECIFIED_DUE_DATE.getValue(),
                ChargeCalculationType.PERCENT_OF_DISBURSEMENT_AMOUNT.getValue())).isInstanceOf(PlatformApiDataValidationException.class);

        assertThatThrownBy(() -> deserializer.validateChargeTimeNCalculationType(ChargeTimeType.SHAREACCOUNT_ACTIVATION.getValue(),
                ChargeCalculationType.PERCENT_OF_AMOUNT.getValue())).isInstanceOf(PlatformApiDataValidationException.class);
    }
}
