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

import static org.apache.fineract.portfolio.charge.ChargeTestSupport.json;
import static org.apache.fineract.portfolio.charge.ChargeTestSupport.validLoanCharge;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashMap;
import java.util.Map;
import org.apache.fineract.infrastructure.core.exception.InvalidJsonException;
import org.apache.fineract.infrastructure.core.exception.PlatformApiDataValidationException;
import org.apache.fineract.infrastructure.core.exception.UnsupportedParameterException;
import org.apache.fineract.infrastructure.core.serialization.FromJsonHelper;
import org.apache.fineract.portfolio.charge.domain.ChargeCalculationType;
import org.apache.fineract.portfolio.charge.domain.ChargeTimeType;
import org.junit.jupiter.api.Test;

class ChargeDefinitionCommandFromApiJsonDeserializerTest {

    private final ChargeDefinitionCommandFromApiJsonDeserializer underTest = new ChargeDefinitionCommandFromApiJsonDeserializer(
            new FromJsonHelper());

    @Test
    void blankCreatePayloadIsRejectedAsInvalidJson() {
        assertThrows(InvalidJsonException.class, () -> underTest.validateForCreate("  "));
        assertThrows(InvalidJsonException.class, () -> underTest.validateForCreate(null));
    }

    @Test
    void unsupportedParametersAreRejected() {
        Map<String, Object> values = validLoanCharge();
        values.put("notSupported", true);

        UnsupportedParameterException exception = assertThrows(UnsupportedParameterException.class,
                () -> underTest.validateForCreate(json(values)));
        assertThat(exception.getUnsupportedParameters()).containsExactly("notSupported");
    }

    @Test
    void missingAppliesToHasStableValidationCode() {
        Map<String, Object> values = validLoanCharge();
        values.remove("chargeAppliesTo");

        PlatformApiDataValidationException exception = assertThrows(PlatformApiDataValidationException.class,
                () -> underTest.validateForCreate(json(values)));
        assertThat(exception.getErrors().get(0).getUserMessageGlobalisationCode())
                .isEqualTo("validation.msg.charge.chargeAppliesTo.cannot.be.blank");
        assertThat(exception.getErrors().get(0).getDefaultUserMessage()).isEqualTo("The parameter `chargeAppliesTo` is mandatory.");
    }

    @Test
    void requiredScalarRulesRejectBlankAndNonPositiveValues() {
        Map<String, Object> values = validLoanCharge();
        values.put("name", " ");
        values.put("currencyCode", "USDX");
        values.put("amount", 0);
        values.put("minCap", 0);
        values.put("maxCap", -1);
        values.put("taxGroupId", 0);

        PlatformApiDataValidationException exception = assertThrows(PlatformApiDataValidationException.class,
                () -> underTest.validateForCreate(json(values)));
        assertThat(exception.getErrors()).extracting("parameterName").contains("name", "currencyCode", "amount", "minCap", "maxCap",
                "taxGroupId");
    }

    @Test
    void loanRulesValidateTimePaymentModeAndCalculationType() {
        Map<String, Object> values = validLoanCharge();
        assertDoesNotThrow(() -> underTest.validateForCreate(json(values)));

        values.put("chargeTimeType", ChargeTimeType.TRANCHE_DISBURSEMENT.getValue());
        values.put("chargeCalculationType", ChargeCalculationType.PERCENT_OF_DISBURSEMENT_AMOUNT.getValue());
        assertDoesNotThrow(() -> underTest.validateForCreate(json(values)));

        values.put("chargePaymentMode", 2);
        assertValidationContains(values, "chargePaymentMode");
    }

    @Test
    void savingsRulesHandleWeeklyMonthlyAndAnnualFees() {
        Map<String, Object> weekly = validLoanCharge();
        weekly.put("chargeAppliesTo", 2);
        weekly.put("chargeTimeType", ChargeTimeType.WEEKLY_FEE.getValue());
        assertDoesNotThrow(() -> underTest.validateForCreate(json(weekly)));

        Map<String, Object> monthly = new HashMap<>(weekly);
        monthly.put("chargeTimeType", ChargeTimeType.MONTHLY_FEE.getValue());
        monthly.put("feeOnMonthDay", "15 Jan");
        monthly.put("monthDayFormat", "dd MMM");
        monthly.put("feeInterval", 1);
        assertDoesNotThrow(() -> underTest.validateForCreate(json(monthly)));

        Map<String, Object> annual = new HashMap<>(weekly);
        annual.put("chargeTimeType", ChargeTimeType.ANNUAL_FEE.getValue());
        annual.put("feeOnMonthDay", "15 Jan");
        annual.put("monthDayFormat", "dd MMM");
        assertDoesNotThrow(() -> underTest.validateForCreate(json(annual)));

        weekly.put("feeOnMonthDay", "15 Jan");
        weekly.put("monthDayFormat", "dd MMM");
        assertValidationContains(weekly, "feeOnMonthDay");
    }

    @Test
    void clientSharesAndWorkingCapitalRulesValidateTheirSpecificOptions() {
        Map<String, Object> client = validLoanCharge();
        client.put("chargeAppliesTo", 3);
        client.put("chargeTimeType", ChargeTimeType.SPECIFIED_DUE_DATE.getValue());
        client.remove("chargePaymentMode");
        client.put("incomeAccountId", 11);
        assertDoesNotThrow(() -> underTest.validateForCreate(json(client)));

        Map<String, Object> shares = new HashMap<>(client);
        shares.remove("incomeAccountId");
        shares.put("chargeAppliesTo", 4);
        shares.put("chargeTimeType", ChargeTimeType.SHAREACCOUNT_ACTIVATION.getValue());
        assertDoesNotThrow(() -> underTest.validateForCreate(json(shares)));
        shares.put("chargeCalculationType", ChargeCalculationType.PERCENT_OF_AMOUNT.getValue());
        assertValidationContains(shares, "chargeCalculationType");

        Map<String, Object> workingCapital = new HashMap<>(client);
        workingCapital.remove("incomeAccountId");
        workingCapital.put("chargeAppliesTo", 5);
        workingCapital.put("chargeTimeType", ChargeTimeType.SPECIFIED_DUE_DATE.getValue());
        workingCapital.put("chargeCalculationType", ChargeCalculationType.FLAT.getValue());
        assertDoesNotThrow(() -> underTest.validateForCreate(json(workingCapital)));
        workingCapital.put("chargeTimeType", ChargeTimeType.DISBURSEMENT.getValue());
        assertValidationContains(workingCapital, "chargeTimeType");
    }

    @Test
    void freeWithdrawalAndPaymentTypeFlagsValidatePositiveFrequenciesAndIds() {
        Map<String, Object> values = validLoanCharge();
        values.put("enableFreeWithdrawalCharge", true);
        values.put("freeWithdrawalFrequency", 1);
        values.put("restartCountFrequency", 2);
        values.put("countFrequencyType", 1);
        values.put("enablePaymentType", true);
        values.put("paymentTypeId", 10);
        assertDoesNotThrow(() -> underTest.validateForCreate(json(values)));

        values.put("freeWithdrawalFrequency", 0);
        values.put("paymentTypeId", 0);
        PlatformApiDataValidationException exception = assertThrows(PlatformApiDataValidationException.class,
                () -> underTest.validateForCreate(json(values)));
        assertThat(exception.getErrors()).extracting("parameterName").contains("freeWithdrawalFrequency", "paymentTypeId");
    }

    @Test
    void feeFrequencyRequiresAnIntervalAndStaysWithinItsRange() {
        Map<String, Object> values = validLoanCharge();
        values.put("feeFrequency", 2);
        assertValidationContains(values, "feeInterval");
        values.put("feeInterval", 1);
        assertDoesNotThrow(() -> underTest.validateForCreate(json(values)));
        values.put("feeFrequency", 4);
        assertValidationContains(values, "feeFrequency");
    }

    @Test
    void updateAllowsOmittedOptionalFieldsAndValidatesPresentFields() {
        assertDoesNotThrow(() -> underTest.validateForUpdate("{}"));
        assertThrows(InvalidJsonException.class, () -> underTest.validateForUpdate(""));

        Map<String, Object> update = validLoanCharge();
        update.put("chargeTimeType", ChargeTimeType.SPECIFIED_DUE_DATE.getValue());
        update.put("chargeCalculationType", 5);
        update.put("chargePaymentMode", 1);
        update.put("feeOnMonthDay", "15 Jan");
        update.put("monthDayFormat", "dd MMM");
        update.put("feeInterval", 2);
        update.put("feeFrequency", 1);
        assertDoesNotThrow(() -> underTest.validateForUpdate(json(update)));

        update.put("chargeCalculationType", 6);
        assertValidationContains(update, "chargeCalculationType");
        update.put("chargeCalculationType", 1);
        update.put("chargePaymentMode", 2);
        assertValidationContains(update, "chargePaymentMode");
    }

    @Test
    void updateCurrentlySkipsPaymentTypeValidationWithoutFreeWithdrawalBlock() {
        // Pins the current observable behavior of a suspected production defect, not the desired validation contract.
        Map<String, Object> update = Map.of("enablePaymentType", true, "paymentTypeId", 0);
        assertDoesNotThrow(() -> underTest.validateForUpdate(json(update)));
    }

    @Test
    void chargeTimeAndCalculationCombinationsFollowDisbursementRules() {
        assertDoesNotThrow(() -> underTest.validateChargeTimeNCalculationType(ChargeTimeType.SHAREACCOUNT_ACTIVATION.getValue(), 1));
        assertThrows(PlatformApiDataValidationException.class,
                () -> underTest.validateChargeTimeNCalculationType(ChargeTimeType.SHAREACCOUNT_ACTIVATION.getValue(), 2));
        assertDoesNotThrow(() -> underTest.validateChargeTimeNCalculationType(ChargeTimeType.TRANCHE_DISBURSEMENT.getValue(), 5));
        assertThrows(PlatformApiDataValidationException.class,
                () -> underTest.validateChargeTimeNCalculationType(ChargeTimeType.DISBURSEMENT.getValue(), 5));
        assertDoesNotThrow(() -> underTest.validateChargeTimeNCalculationType(ChargeTimeType.DISBURSEMENT.getValue(), 1));
    }

    private static void assertValidationContains(Map<String, Object> values, String parameter) {
        PlatformApiDataValidationException exception = assertThrows(PlatformApiDataValidationException.class,
                () -> new ChargeDefinitionCommandFromApiJsonDeserializer(new FromJsonHelper()).validateForCreate(json(values)));
        assertThat(exception.getErrors()).extracting("parameterName").contains(parameter);
    }
}
