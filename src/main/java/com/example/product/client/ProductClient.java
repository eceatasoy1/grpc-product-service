package com.example.product.client;

import com.example.product.Product;
import com.example.product.ProductListRequest;
import com.example.product.ProductListResponse;
import com.example.product.ProductRequest;
import com.example.product.ProductServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;

import java.util.Iterator;
import java.util.concurrent.TimeUnit;

/**
 * Client that exercises every RPC of ProductService.
 */
public class ProductClient {

    public static final String HOST = "localhost";
    public static final int PORT = 9090;
    private static final long DEADLINE_SECONDS = 2;

    private final ProductServiceGrpc.ProductServiceBlockingStub blockingStub;

    public ProductClient(ManagedChannel channel) {
        this.blockingStub = ProductServiceGrpc.newBlockingStub(channel);
    }

    // ---------- Task 4.1 + 4.3: unary call with a 2-second deadline ----------
    public void getProduct(int productId) {
        try {
            Product product = blockingStub
                    .withDeadlineAfter(DEADLINE_SECONDS, TimeUnit.SECONDS)
                    .getProduct(ProductRequest.newBuilder().setProductId(productId).build());
            System.out.println("  " + format(product));
        } catch (StatusRuntimeException e) {
            handleError("GetProduct(" + productId + ")", e);
        }
    }

    // ---------- Task 4.1: GetAvailableProducts ----------
    public void getAvailableProducts() {
        try {
            ProductListResponse response = blockingStub
                    .withDeadlineAfter(DEADLINE_SECONDS, TimeUnit.SECONDS)
                    .getAvailableProducts(ProductListRequest.getDefaultInstance());
            System.out.println("  " + response.getProductsCount() + " available products:");
            response.getProductsList().forEach(p -> System.out.println("  " + format(p)));
        } catch (StatusRuntimeException e) {
            handleError("GetAvailableProducts", e);
        }
    }

    // ---------- Task 4.4: server streaming (blocking iterator) ----------
    public void streamProducts() {
        try {
            Iterator<Product> stream = blockingStub
                    .withDeadlineAfter(30, TimeUnit.SECONDS)
                    .streamProducts(ProductListRequest.getDefaultInstance());
            int count = 0;
            // Each element is printed the moment it arrives from the server.
            while (stream.hasNext()) {
                Product product = stream.next();
                count++;
                System.out.println("  received #" + count + " -> " + format(product));
            }
            System.out.println("  Stream completed, " + count + " products received.");
        } catch (StatusRuntimeException e) {
            handleError("StreamProducts", e);
        }
    }

    // ---------- Task 4.2 + 4.3: error handling ----------
    private void handleError(String operation, StatusRuntimeException e) {
        Status.Code code = e.getStatus().getCode();
        switch (code) {
            case NOT_FOUND -> System.out.println("  " + operation + " -> NOT_FOUND verified: "
                    + e.getStatus().getDescription());
            case DEADLINE_EXCEEDED -> System.out.println("  " + operation
                    + " -> DEADLINE_EXCEEDED: server did not respond within " + DEADLINE_SECONDS + " seconds");
            case UNAVAILABLE -> System.out.println("  " + operation
                    + " -> UNAVAILABLE: is the server running on " + HOST + ":" + PORT + "?");
            default -> System.out.println("  " + operation + " -> " + code + ": " + e.getStatus().getDescription());
        }
    }

    private static String format(Product p) {
        return String.format("#%d %-38s | %-11s | %9.2f TL | %-11s | rating %.1f | %s",
                p.getProductId(), p.getName(), p.getCategory(), p.getPrice(),
                p.getAvailable() ? "available" : "unavailable", p.getRating(), p.getDescription());
    }

    public static void main(String[] args) throws InterruptedException {
        ManagedChannel channel = ManagedChannelBuilder.forAddress(HOST, PORT)
                .usePlaintext()
                .build();
        try {
            ProductClient client = new ProductClient(channel);

            System.out.println("=== 1) GetProduct for existing IDs (deadline: 2s) ===");
            for (int id : new int[]{1, 4, 7}) {
                client.getProduct(id);
            }

            System.out.println("\n=== 2) GetAvailableProducts ===");
            client.getAvailableProducts();

            System.out.println("\n=== 3) Error handling: unknown product ID 999 ===");
            client.getProduct(999);

            System.out.println("\n=== 4) StreamProducts (server streaming) ===");
            client.streamProducts();
        } finally {
            // Close the channel gracefully
            channel.shutdown().awaitTermination(5, TimeUnit.SECONDS);
            System.out.println("\nChannel closed.");
        }
    }
}
