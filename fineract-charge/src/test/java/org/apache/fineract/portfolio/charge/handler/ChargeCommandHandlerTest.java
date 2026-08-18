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
import org.mockito.Mockito;

class ChargeCommandHandlerTest {

    private final ChargeWritePlatformService service = Mockito.mock(ChargeWritePlatformService.class);
    private final JsonCommand command = Mockito.mock(JsonCommand.class);
    private final CommandProcessingResult result = Mockito.mock(CommandProcessingResult.class);

    @Test
    void createDelegatesCommandAndReturnsResult() {
        when(service.createCharge(command)).thenReturn(result);
        assertThat(new CreateChargeDefinitionCommandHandler(service).processCommand(command)).isSameAs(result);
        verify(service).createCharge(command);
    }

    @Test
    void updateDelegatesEntityIdAndCommand() {
        when(command.entityId()).thenReturn(17L);
        when(service.updateCharge(17L, command)).thenReturn(result);
        assertThat(new UpdateChargeDefinitionCommandHandler(service).processCommand(command)).isSameAs(result);
        verify(service).updateCharge(17L, command);
    }

    @Test
    void deleteDelegatesEntityId() {
        when(command.entityId()).thenReturn(18L);
        when(service.deleteCharge(18L)).thenReturn(result);
        assertThat(new DeleteChargeDefinitionCommandHandler(service).processCommand(command)).isSameAs(result);
        verify(service).deleteCharge(18L);
    }
}
