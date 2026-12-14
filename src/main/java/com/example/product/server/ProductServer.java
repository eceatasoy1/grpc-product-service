package com.example.product.server;

import com.example.product.repository.ProductRepository;
import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.TimeUnit;

/**
 * Starts the Product gRPC server on localhost:9090.
 */
public class ProductServer {

    public static final String HOST = "localhost";
    public static final int PORT = 9090;

    private Server server;

    public void start() throws IOException {
        server = NettyServerBuilder.forAddress(new InetSocketAddress(HOST, PORT))
                .addService(new ProductServiceImpl(new ProductRepository()))
                .build()
                .start();
        System.out.println("[server] ProductService started on " + HOST + ":" + PORT);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("[server] Shutting down...");
            try {
                ProductServer.this.stop();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }));
    }

    public void stop() throws InterruptedException {
        if (server != null) {
            server.shutdown().awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    public void blockUntilShutdown() throws InterruptedException {
        if (server != null) {
            server.awaitTermination();
        }
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        ProductServer productServer = new ProductServer();
        productServer.start();
        productServer.blockUntilShutdown();
    }
}
