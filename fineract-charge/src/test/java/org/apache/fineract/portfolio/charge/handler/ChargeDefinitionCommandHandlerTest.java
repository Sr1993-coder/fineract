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
package org.apache.fineract.portfolio.charge.handler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.apache.fineract.infrastructure.core.api.JsonCommand;
import org.apache.fineract.infrastructure.core.data.CommandProcessingResult;
import org.apache.fineract.portfolio.charge.service.ChargeWritePlatformService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ChargeDefinitionCommandHandlerTest {

    private static final Long CHARGE_ID = 33L;

    @Mock
    private ChargeWritePlatformService writePlatformService;

    @Mock
    private JsonCommand command;

    private final CommandProcessingResult result = CommandProcessingResult.empty();

    @Test
    void createDelegatesTheWholeCommandToTheWriteService() {
        when(writePlatformService.createCharge(command)).thenReturn(result);

        assertThat(new CreateChargeDefinitionCommandHandler(writePlatformService).processCommand(command)).isSameAs(result);
        verify(writePlatformService).createCharge(command);
    }

    @Test
    void updateDelegatesTheEntityIdAndCommandToTheWriteService() {
        when(command.entityId()).thenReturn(CHARGE_ID);
        when(writePlatformService.updateCharge(CHARGE_ID, command)).thenReturn(result);

        assertThat(new UpdateChargeDefinitionCommandHandler(writePlatformService).processCommand(command)).isSameAs(result);
        verify(writePlatformService).updateCharge(CHARGE_ID, command);
    }

    @Test
    void deleteDelegatesOnlyTheEntityIdToTheWriteService() {
        when(command.entityId()).thenReturn(CHARGE_ID);
        when(writePlatformService.deleteCharge(CHARGE_ID)).thenReturn(result);

        assertThat(new DeleteChargeDefinitionCommandHandler(writePlatformService).processCommand(command)).isSameAs(result);
        verify(writePlatformService).deleteCharge(CHARGE_ID);
    }
}
