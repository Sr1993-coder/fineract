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
package org.apache.fineract.portfolio.charge;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.JsonElement;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import org.apache.fineract.infrastructure.core.api.JsonCommand;
import org.apache.fineract.infrastructure.core.serialization.FromJsonHelper;

public final class ChargeTestSupport {

    private static final FromJsonHelper FROM_JSON_HELPER = new FromJsonHelper();

    private ChargeTestSupport() {}

    public static Map<String, Object> validLoanCharge() {
        Map<String, Object> values = new HashMap<>();
        values.put("name", "Loan charge");
        values.put("amount", BigDecimal.valueOf(25));
        values.put("currencyCode", "USD");
        values.put("chargeAppliesTo", 1);
        values.put("chargeTimeType", 1);
        values.put("chargeCalculationType", 1);
        values.put("chargePaymentMode", 0);
        values.put("penalty", false);
        values.put("active", true);
        values.put("locale", "en");
        return values;
    }

    public static Map<String, Object> validSavingsCharge() {
        Map<String, Object> values = validLoanCharge();
        values.put("name", "Savings charge");
        values.put("chargeAppliesTo", 2);
        values.put("chargeTimeType", 5);
        return values;
    }

    public static Map<String, Object> validClientCharge() {
        Map<String, Object> values = validLoanCharge();
        values.put("name", "Client charge");
        values.put("chargeAppliesTo", 3);
        values.put("chargeTimeType", 2);
        values.remove("chargePaymentMode");
        return values;
    }

    public static Map<String, Object> validShareCharge() {
        Map<String, Object> values = validLoanCharge();
        values.put("name", "Share charge");
        values.put("chargeAppliesTo", 4);
        values.put("chargeTimeType", 13);
        values.remove("chargePaymentMode");
        return values;
    }

    public static Map<String, Object> validWorkingCapitalLoanCharge() {
        Map<String, Object> values = validLoanCharge();
        values.put("name", "Working capital charge");
        values.put("chargeAppliesTo", 5);
        values.put("chargeTimeType", 2);
        values.remove("chargePaymentMode");
        return values;
    }

    public static String json(Map<String, Object> values) {
        try {
            return new ObjectMapper().writeValueAsString(values);
        } catch (JsonProcessingException e) {
            throw new AssertionError(e);
        }
    }

    public static JsonCommand command(Map<String, Object> values) {
        String json = json(values);
        JsonElement parsed = FROM_JSON_HELPER.parse(json);
        return JsonCommand.fromJsonElement(null, parsed, FROM_JSON_HELPER);
    }

    public static FromJsonHelper fromJsonHelper() {
        return FROM_JSON_HELPER;
    }
}
