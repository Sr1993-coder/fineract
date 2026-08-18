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
package org.apache.fineract.portfolio.charge.exception;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;
import org.apache.fineract.portfolio.charge.exception.LoanChargeCannotBeDeletedException.LoanChargeCannotBeDeletedReason;
import org.apache.fineract.portfolio.charge.exception.LoanChargeCannotBePayedException.LoanChargeCannotBePayedReason;
import org.apache.fineract.portfolio.charge.exception.LoanChargeCannotBeUpdatedException.LoanChargeCannotBeUpdatedReason;
import org.apache.fineract.portfolio.charge.exception.LoanChargeCannotBeWaivedException.LoanChargeCannotBeWaivedReason;
import org.apache.fineract.portfolio.charge.exception.LoanChargeWaiveCannotBeReversedException.LoanChargeWaiveCannotUndoReason;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class LoanChargeExceptionTest {

    @ParameterizedTest
    @MethodSource("deletedReasons")
    void deletedReasonsBecomeDomainExceptions(LoanChargeCannotBeDeletedReason reason) {
        LoanChargeCannotBeDeletedException exception = new LoanChargeCannotBeDeletedException(reason, 4L);
        assertException(exception, reason.errorCode(), reason.errorMessage(), 4L);
    }

    static Stream<Arguments> deletedReasons() {
        return Stream.of(LoanChargeCannotBeDeletedReason.values()).map(Arguments::of);
    }

    @ParameterizedTest
    @MethodSource("updatedReasons")
    void updatedReasonsBecomeDomainExceptions(LoanChargeCannotBeUpdatedReason reason) {
        LoanChargeCannotBeUpdatedException exception = new LoanChargeCannotBeUpdatedException(reason, 4L);
        assertException(exception, reason.errorCode(), reason.errorMessage(), 4L);
    }

    static Stream<Arguments> updatedReasons() {
        return Stream.of(LoanChargeCannotBeUpdatedReason.values()).map(Arguments::of);
    }

    @ParameterizedTest
    @MethodSource("waivedReasons")
    void waivedReasonsBecomeDomainExceptions(LoanChargeCannotBeWaivedReason reason) {
        LoanChargeCannotBeWaivedException exception = new LoanChargeCannotBeWaivedException(reason, 4L);
        assertException(exception, reason.errorCode(), reason.errorMessage(), 4L);
    }

    static Stream<Arguments> waivedReasons() {
        return Stream.of(LoanChargeCannotBeWaivedReason.values()).map(Arguments::of);
    }

    @ParameterizedTest
    @MethodSource("payedReasons")
    void payedReasonsBecomeDomainExceptions(LoanChargeCannotBePayedReason reason) {
        LoanChargeCannotBePayedException exception = new LoanChargeCannotBePayedException(reason, 4L);
        assertException(exception, reason.errorCode(), reason.errorMessage(), 4L);
    }

    static Stream<Arguments> payedReasons() {
        return Stream.of(LoanChargeCannotBePayedReason.values()).map(Arguments::of);
    }

    @ParameterizedTest
    @MethodSource("undoReasons")
    void undoReasonsBecomeDomainExceptions(LoanChargeWaiveCannotUndoReason reason) {
        LoanChargeWaiveCannotBeReversedException exception = new LoanChargeWaiveCannotBeReversedException(reason, 4L);
        assertException(exception, reason.errorCode(), reason.errorMessage(), 4L);
    }

    static Stream<Arguments> undoReasons() {
        return Stream.of(LoanChargeWaiveCannotUndoReason.values()).map(Arguments::of);
    }

    @org.junit.jupiter.api.Test
    void notFoundExceptionCarriesItsLookupArguments() {
        LoanChargeNotFoundException byId = new LoanChargeNotFoundException(4L);
        assertThat(byId.getGlobalisationMessageCode()).isEqualTo("error.msg.loanCharge.id.invalid");
        assertThat(byId.getDefaultUserMessage()).contains("4");
        assertThat(byId.getDefaultUserMessageArgs()).containsExactly(4L);

        LoanChargeNotFoundException byLoan = new LoanChargeNotFoundException(4L, 8L);
        assertThat(byLoan.getGlobalisationMessageCode()).isEqualTo("error.msg.loanCharge.id.invalid.for.given.loan");
        assertThat(byLoan.getDefaultUserMessageArgs()).containsExactly(4L, 8L);
    }

    private static void assertException(org.apache.fineract.infrastructure.core.exception.AbstractPlatformException exception, String code,
            String message, Long id) {
        assertThat(exception.getGlobalisationMessageCode()).isEqualTo(code);
        assertThat(exception.getDefaultUserMessage()).isEqualTo(message);
        assertThat(exception.getDefaultUserMessageArgs()).containsExactly(id);
    }
}
