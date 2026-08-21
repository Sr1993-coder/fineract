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

class ChargeConvertersTest {

    private final ChargeCalculationTypeConverter calculationTypeConverter = new ChargeCalculationTypeConverter();
    private final ChargePaymentModeConverter paymentModeConverter = new ChargePaymentModeConverter();

    @Test
    void calculationTypeIsPersistedAsItsNumericValue() {
        assertThat(calculationTypeConverter.convertToDatabaseColumn(ChargeCalculationType.PERCENT_OF_INTEREST)).isEqualTo(4);
        assertThat(calculationTypeConverter.convertToDatabaseColumn(ChargeCalculationType.INVALID)).isZero();
    }

    @Test
    void calculationTypeRoundTripsThroughTheDatabaseRepresentation() {
        for (final ChargeCalculationType type : ChargeCalculationType.values()) {
            final Integer dbValue = calculationTypeConverter.convertToDatabaseColumn(type);
            assertThat(calculationTypeConverter.convertToEntityAttribute(dbValue)).isEqualTo(type);
        }
    }

    @Test
    void calculationTypeMapsNullsAndUnknownDatabaseValues() {
        assertThat(calculationTypeConverter.convertToDatabaseColumn(null)).isNull();
        assertThat(calculationTypeConverter.convertToEntityAttribute(null)).isNull();
        assertThat(calculationTypeConverter.convertToEntityAttribute(42)).isEqualTo(ChargeCalculationType.INVALID);
    }

    @Test
    void paymentModeIsPersistedAsItsNumericValue() {
        assertThat(paymentModeConverter.convertToDatabaseColumn(ChargePaymentMode.REGULAR)).isZero();
        assertThat(paymentModeConverter.convertToDatabaseColumn(ChargePaymentMode.ACCOUNT_TRANSFER)).isEqualTo(1);
    }

    @Test
    void paymentModeRoundTripsThroughTheDatabaseRepresentation() {
        for (final ChargePaymentMode mode : ChargePaymentMode.values()) {
            final Integer dbValue = paymentModeConverter.convertToDatabaseColumn(mode);
            assertThat(paymentModeConverter.convertToEntityAttribute(dbValue)).isEqualTo(mode);
        }
    }

    @Test
    void paymentModeMapsNullsAndUnknownDatabaseValues() {
        assertThat(paymentModeConverter.convertToDatabaseColumn(null)).isNull();
        assertThat(paymentModeConverter.convertToEntityAttribute(null)).isNull();
        assertThat(paymentModeConverter.convertToEntityAttribute(7)).isEqualTo(ChargePaymentMode.REGULAR);
    }
}
