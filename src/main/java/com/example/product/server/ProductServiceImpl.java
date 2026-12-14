package com.example.product.server;

import com.example.product.Product;
import com.example.product.ProductListRequest;
import com.example.product.ProductListResponse;
import com.example.product.ProductRequest;
import com.example.product.ProductServiceGrpc;
import com.example.product.repository.ProductRepository;
import io.grpc.Context;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;

import java.util.List;

/**
 * gRPC implementation of ProductService.
 */
public class ProductServiceImpl extends ProductServiceGrpc.ProductServiceImplBase {

    /**
     * Artificial delay (ms) applied to GetProduct, used ONLY to test the client's
     * 2-second deadline (Task 4.3). Disabled (0) by default. Enable with:
     *   -Dproduct.simulateDelayMs=3000
     */
    private static final long SIMULATED_DELAY_MS =
            Long.getLong("product.simulateDelayMs", 0L);

    private final ProductRepository repository;

    public ProductServiceImpl(ProductRepository repository) {
        this.repository = repository;
    }

    @Override
    public void getProduct(ProductRequest request, StreamObserver<Product> responseObserver) {
        try {
            if (SIMULATED_DELAY_MS > 0) {
                System.out.printf("[server] GetProduct: simulating %d ms delay%n", SIMULATED_DELAY_MS);
                Thread.sleep(SIMULATED_DELAY_MS);
                if (Context.current().isCancelled()) {
                    System.out.println("[server] GetProduct: client deadline exceeded / cancelled, response dropped");
                    return;
                }
            }

            int id = request.getProductId();
            System.out.println("[server] GetProduct id=" + id);
            repository.findById(id).ifPresentOrElse(
                    product -> {
                        responseObserver.onNext(product);
                        responseObserver.onCompleted();
                    },
                    () -> responseObserver.onError(Status.NOT_FOUND
                            .withDescription("Product with ID " + id + " was not found")
                            .asRuntimeException()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            responseObserver.onError(Status.CANCELLED.withDescription("Interrupted").asRuntimeException());
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Unexpected error: " + e.getMessage())
                    .withCause(e)
                    .asRuntimeException());
        }
    }

    @Override
    public void getAvailableProducts(ProductListRequest request,
                                     StreamObserver<ProductListResponse> responseObserver) {
        try {
            System.out.println("[server] GetAvailableProducts");
            ProductListResponse response = ProductListResponse.newBuilder()
                    .addAllProducts(repository.findAvailable())
                    .build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Could not list products: " + e.getMessage())
                    .withCause(e)
                    .asRuntimeException());
        }
    }

    @Override
    public void streamProducts(ProductListRequest request, StreamObserver<Product> responseObserver) {
        try {
            List<Product> available = repository.findAvailable();
            System.out.println("[server] StreamProducts: streaming " + available.size() + " products");
            for (Product product : available) {
                if (Context.current().isCancelled()) {
                    System.out.println("[server] StreamProducts: client cancelled, stopping stream");
                    return;
                }
                responseObserver.onNext(product);
            }
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Streaming failed: " + e.getMessage())
                    .withCause(e)
                    .asRuntimeException());
        }
    }
}
