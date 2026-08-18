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
package org.apache.fineract.portfolio.charge.api;

import static org.apache.fineract.commands.domain.CommandWrapperConstants.ACTION_CREATE;
import static org.apache.fineract.commands.domain.CommandWrapperConstants.ACTION_DELETE;
import static org.apache.fineract.commands.domain.CommandWrapperConstants.ACTION_UPDATE;
import static org.apache.fineract.commands.domain.CommandWrapperConstants.ENTITY_CHARGE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.UriInfo;
import java.util.List;
import org.apache.fineract.commands.domain.CommandWrapper;
import org.apache.fineract.commands.service.PortfolioCommandSourceWritePlatformService;
import org.apache.fineract.infrastructure.core.api.ApiRequestParameterHelper;
import org.apache.fineract.infrastructure.core.data.CommandProcessingResult;
import org.apache.fineract.infrastructure.core.data.EnumOptionData;
import org.apache.fineract.infrastructure.core.serialization.ApiRequestJsonSerializationSettings;
import org.apache.fineract.infrastructure.core.serialization.DefaultToApiJsonSerializer;
import org.apache.fineract.infrastructure.security.service.PlatformSecurityContext;
import org.apache.fineract.portfolio.charge.data.ChargeData;
import org.apache.fineract.portfolio.charge.request.ChargeRequest;
import org.apache.fineract.portfolio.charge.service.ChargeReadPlatformService;
import org.apache.fineract.useradministration.domain.AppUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ChargesApiResourceTest {

    @Mock
    private PlatformSecurityContext context;
    @Mock
    private ChargeReadPlatformService readPlatformService;
    @Mock
    private DefaultToApiJsonSerializer<ChargeData> toApiJsonSerializer;
    @Mock
    private ApiRequestParameterHelper apiRequestParameterHelper;
    @Mock
    private PortfolioCommandSourceWritePlatformService commandsSourceWritePlatformService;
    @Mock
    private AppUser user;
    @Mock
    private UriInfo uriInfo;
    @Mock
    private ApiRequestJsonSerializationSettings settings;
    @Mock
    private ChargeData charge;
    @Mock
    private ChargeData template;
    @Mock
    private ChargeRequest chargeRequest;
    @Mock
    private CommandProcessingResult commandResult;

    @InjectMocks
    private ChargesApiResource underTest;

    @Test
    void getEndpointsValidateReadPermissionBeforeDelegating() {
        List<ChargeData> charges = List.of(charge);
        when(context.authenticatedUser()).thenReturn(user);
        when(readPlatformService.retrieveAllCharges()).thenReturn(charges);
        when(readPlatformService.retrieveNewChargeDetails(2L, 7L)).thenReturn(template);

        assertThat(underTest.retrieveAllCharges()).isSameAs(charges);
        assertThat(underTest.retrieveNewChargeDetails(2L, 7L)).isSameAs(template);

        InOrder order = inOrder(context, user, readPlatformService);
        order.verify(context).authenticatedUser();
        order.verify(user).validateHasReadPermission("CHARGE");
        order.verify(readPlatformService).retrieveAllCharges();
        order.verify(context).authenticatedUser();
        order.verify(user).validateHasReadPermission("CHARGE");
        order.verify(readPlatformService).retrieveNewChargeDetails(2L, 7L);
    }

    @Test
    void retrieveChargeReturnsPlainChargeWhenTemplateIsNotRequested() {
        when(context.authenticatedUser()).thenReturn(user);
        when(uriInfo.getQueryParameters()).thenReturn(new MultivaluedHashMap<>());
        when(apiRequestParameterHelper.process(any())).thenReturn(settings);
        when(settings.isTemplate()).thenReturn(false);
        when(readPlatformService.retrieveCharge(9L)).thenReturn(charge);

        assertThat(underTest.retrieveCharge(9L, uriInfo)).isSameAs(charge);
        InOrder order = inOrder(context, user, readPlatformService);
        order.verify(context).authenticatedUser();
        order.verify(user).validateHasReadPermission("CHARGE");
        order.verify(readPlatformService).retrieveCharge(9L);
        verify(readPlatformService, never()).retrieveNewChargeDetails();
    }

    @Test
    void retrieveChargeMergesTemplateDataOnlyWhenRequested() {
        when(context.authenticatedUser()).thenReturn(user);
        when(uriInfo.getQueryParameters()).thenReturn(new MultivaluedHashMap<>());
        when(apiRequestParameterHelper.process(any())).thenReturn(settings);
        when(settings.isTemplate()).thenReturn(true);
        ChargeData chargeData = ChargeData.builder()
                .chargeAppliesTo(new EnumOptionData(2L, "chargeAppliesTo.savings", "Savings"))
                .chargeTimeType(new EnumOptionData(7L, "chargeTimeType.monthlyFee", "Monthly Fee")).build();
        ChargeData templateData = ChargeData.builder().build();
        when(readPlatformService.retrieveCharge(9L)).thenReturn(chargeData);
        when(readPlatformService.retrieveNewChargeDetails(2L, 7L)).thenReturn(templateData);

        ChargeData result = underTest.retrieveCharge(9L, uriInfo);

        assertThat(result).isNotSameAs(chargeData);
        InOrder order = inOrder(context, user, readPlatformService);
        order.verify(context).authenticatedUser();
        order.verify(user).validateHasReadPermission("CHARGE");
        order.verify(readPlatformService).retrieveCharge(9L);
        order.verify(readPlatformService).retrieveNewChargeDetails(2L, 7L);
    }

    @Test
    void createChargeSerializesRequestAndBuildsCreateWrapper() {
        when(toApiJsonSerializer.serialize(chargeRequest)).thenReturn("{\"name\":\"fee\"}");
        when(commandsSourceWritePlatformService.logCommandSource(any())).thenReturn(commandResult);

        assertThat(underTest.createCharge(chargeRequest)).isSameAs(commandResult);

        CommandWrapper wrapper = captureCommand();
        assertThat(wrapper.getActionName()).isEqualTo(ACTION_CREATE);
        assertThat(wrapper.getEntityName()).isEqualTo(ENTITY_CHARGE);
        assertThat(wrapper.getEntityId()).isNull();
        assertThat(wrapper.getJson()).isEqualTo("{\"name\":\"fee\"}");
    }

    @Test
    void updateChargeSerializesRequestAndBuildsUpdateWrapper() {
        when(toApiJsonSerializer.serialize(chargeRequest)).thenReturn("{\"amount\":5}");
        when(commandsSourceWritePlatformService.logCommandSource(any())).thenReturn(commandResult);

        assertThat(underTest.updateCharge(9L, chargeRequest)).isSameAs(commandResult);

        CommandWrapper wrapper = captureCommand();
        assertThat(wrapper.getActionName()).isEqualTo(ACTION_UPDATE);
        assertThat(wrapper.getEntityName()).isEqualTo(ENTITY_CHARGE);
        assertThat(wrapper.getEntityId()).isEqualTo(9L);
        assertThat(wrapper.getJson()).isEqualTo("{\"amount\":5}");
    }

    @Test
    void deleteChargeBuildsDeleteWrapperForTheRequestedEntity() {
        when(commandsSourceWritePlatformService.logCommandSource(any())).thenReturn(commandResult);

        assertThat(underTest.deleteCharge(9L)).isSameAs(commandResult);

        CommandWrapper wrapper = captureCommand();
        assertThat(wrapper.getActionName()).isEqualTo(ACTION_DELETE);
        assertThat(wrapper.getEntityName()).isEqualTo(ENTITY_CHARGE);
        assertThat(wrapper.getEntityId()).isEqualTo(9L);
        assertThat(wrapper.getJson()).isEqualTo("{}");
    }

    private CommandWrapper captureCommand() {
        ArgumentCaptor<CommandWrapper> captor = ArgumentCaptor.forClass(CommandWrapper.class);
        verify(commandsSourceWritePlatformService).logCommandSource(captor.capture());
        return captor.getValue();
    }
}
