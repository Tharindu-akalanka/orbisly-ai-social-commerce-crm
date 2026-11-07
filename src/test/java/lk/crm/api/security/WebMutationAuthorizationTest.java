package lk.crm.api.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import lk.crm.api.catalog.ProductController;
import lk.crm.api.catalog.ProductRequest;
import lk.crm.api.conversation.ConversationController;
import lk.crm.api.conversation.ConversationRequest;
import lk.crm.api.conversation.ConversationUpdateRequest;
import lk.crm.api.customer.CustomerController;
import lk.crm.api.customer.CustomerRequest;
import lk.crm.api.customer.CustomerUpdateRequest;
import lk.crm.api.message.MessageController;
import lk.crm.api.message.MessageRequest;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

class WebMutationAuthorizationTest {
    @Test
    void customerAndConversationMutationsExcludeReadOnlyAnalysts() throws Exception {
        assertAgentMutation(CustomerController.class.getMethod("create", CustomerRequest.class));
        assertAgentMutation(CustomerController.class.getMethod("update", UUID.class, CustomerUpdateRequest.class));
        assertAgentMutation(ConversationController.class.getMethod("create", ConversationRequest.class));
        assertAgentMutation(
                ConversationController.class.getMethod("updateLabels", UUID.class, ConversationUpdateRequest.class));
        assertAgentMutation(MessageController.class.getMethod("create", UUID.class, MessageRequest.class));
    }

    @Test
    void catalogMutationsAreRestrictedToCatalogRoles() throws Exception {
        assertRoleMutation(
                ProductController.class.getMethod("create", ProductRequest.class),
                "hasAnyRole('TENANT_OWNER','ADMIN','CATALOG_MANAGER')");
        assertRoleMutation(
                ProductController.class.getMethod("update", UUID.class, ProductRequest.class),
                "hasAnyRole('TENANT_OWNER','ADMIN','CATALOG_MANAGER')");
    }

    private static void assertAgentMutation(java.lang.reflect.Method method) {
        assertRoleMutation(method, "hasAnyRole('TENANT_OWNER','ADMIN','SALES_AGENT','SUPPORT_AGENT')");
    }

    private static void assertRoleMutation(java.lang.reflect.Method method, String expectedExpression) {
        PreAuthorize authorization = method.getAnnotation(PreAuthorize.class);
        assertTrue(authorization != null, method.getName() + " must have method authorization");
        assertEquals(expectedExpression, authorization.value());
    }
}
