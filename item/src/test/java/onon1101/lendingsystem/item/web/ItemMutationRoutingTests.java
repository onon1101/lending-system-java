package onon1101.lendingsystem.item.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import onon1101.lendingsystem.item.delete.DeleteItemCommand;
import onon1101.lendingsystem.item.delete.DeleteItemController;
import onon1101.lendingsystem.item.delete.DeleteItemResult;
import onon1101.lendingsystem.item.delete.DeleteItemUseCase;
import onon1101.lendingsystem.item.update.UpdateItemController;
import onon1101.lendingsystem.item.update.UpdateItemResult;
import onon1101.lendingsystem.item.update.UpdateItemUseCase;
import onon1101.lendingsystem.shared.domain.Result;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

class ItemMutationRoutingTests {
    @Test
    void putTakesIdentifierFromPathAndReplacesEditableFields() {
        var service = mock(UpdateItemUseCase.class);
        when(service.update(any()))
                .thenReturn(
                        Mono.just(
                                Result.success(
                                        new UpdateItemResult(
                                                "item-1", "Updated", null, Instant.EPOCH))));
        var client = WebTestClient.bindToController(new UpdateItemController(service)).build();
        client.put()
                .uri("/api/v1/items/item-1")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(
                        """
                        {"name":"Updated","description":null,"quantity":1,"isAdult":false}
                        """)
                .exchange()
                .expectStatus()
                .isOk();
        verify(service)
                .update(
                        argThat(
                                command ->
                                        command.itemId().equals("item-1")
                                                && command.name().equals("Updated")
                                                && command.description() == null));
        client.post()
                .uri("/api/v1/items/update")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{}")
                .exchange()
                .expectStatus()
                .isEqualTo(405);
        verifyNoMoreInteractions(service);
    }

    @Test
    void deleteUsesPathWithoutARequestBody() {
        var service = mock(DeleteItemUseCase.class);
        when(service.delete(any()))
                .thenReturn(
                        Mono.just(Result.success(new DeleteItemResult("item-1", Instant.EPOCH))));
        var client = WebTestClient.bindToController(new DeleteItemController(service)).build();
        client.delete().uri("/api/v1/items/item-1").exchange().expectStatus().isOk();
        verify(service).delete(new DeleteItemCommand("item-1"));
        client.post()
                .uri("/api/v1/item/delete")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"itemId\":\"item-1\"}")
                .exchange()
                .expectStatus()
                .isNotFound();
        verifyNoMoreInteractions(service);
    }
}
