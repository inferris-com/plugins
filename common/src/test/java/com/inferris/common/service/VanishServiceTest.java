package com.inferris.common.service;

import com.inferris.common.domain.player.VanishedPlayer;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class VanishServiceTest {
    private final UUID mojangId = UUID.randomUUID();
    private final VanishedPlayer row = new VanishedPlayer(UUID.randomUUID(), mojangId, UUID.randomUUID(), "Staff", "1");

    @Test
    void snapshotsUseMojangIdentityAndReconcileRemoval() {
        var calls = new AtomicInteger();
        var state = new VanishService(null, null, () -> CompletableFuture.completedFuture(
                calls.getAndIncrement() == 0 ? List.of(row) : List.of()));
        assertFalse(state.isPubliclyVisible(mojangId));
        state.refresh().join();
        assertTrue(state.isReady());
        assertTrue(state.isVanished(mojangId));
        assertFalse(state.isVanished(row.id()));
        assertFalse(state.isPubliclyVisible(mojangId));
        state.refresh().join();
        assertTrue(state.isPubliclyVisible(mojangId));
    }

    @Test
    void failedRefreshRetainsSnapshotAndSubsequentRefreshRecovers() {
        var calls = new AtomicInteger();
        var state = new VanishService(null, null, () -> switch (calls.getAndIncrement()) {
            case 0 -> CompletableFuture.completedFuture(List.of(row));
            case 1 -> CompletableFuture.failedFuture(new IllegalStateException("offline"));
            default -> CompletableFuture.completedFuture(List.of());
        });
        state.refresh().join();
        assertThrows(java.util.concurrent.CompletionException.class, () -> state.refresh().join());
        assertTrue(state.isVanished(mojangId));
        state.refresh().join();
        assertFalse(state.isVanished(mojangId));
    }

    @Test
    void concurrentRefreshesCannotApplyOutOfOrder() {
        var first = new CompletableFuture<List<VanishedPlayer>>();
        var second = new CompletableFuture<List<VanishedPlayer>>();
        var calls = new AtomicInteger();
        var state = new VanishService(null, null, () -> calls.getAndIncrement() == 0 ? first : second);
        var a = state.refresh();
        var b = state.refresh();
        assertSame(b, state.refresh());
        assertSame(b, state.refresh());
        assertEquals(1, calls.get());
        first.complete(List.of(row));
        a.join();
        second.complete(List.of());
        b.join();
        assertEquals(2, calls.get());
        assertFalse(state.isVanished(mojangId));
    }

    @Test
    void statusRefreshesAndDoesNotReportStaleStateOnFailure() {
        var calls = new AtomicInteger();
        var state = new VanishService(null, null, () -> switch (calls.getAndIncrement()) {
            case 0 -> CompletableFuture.completedFuture(List.of(row));
            case 1 -> CompletableFuture.failedFuture(new IllegalStateException("offline"));
            default -> CompletableFuture.completedFuture(List.of());
        });
        assertTrue(state.status(mojangId).join());
        assertThrows(java.util.concurrent.CompletionException.class, () -> state.status(mojangId).join());
        assertTrue(state.isVanished(mojangId));
        assertFalse(state.status(mojangId).join());
    }

}
