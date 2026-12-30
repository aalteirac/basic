package com.example.pictures;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicInteger;

/** A local stand-in for the image sites, so tests need no internet. */
class StubImageSite {

    private final HttpServer server;
    private final AtomicInteger requests = new AtomicInteger();
    private volatile int status;
    private volatile byte[] body;
    private volatile int failAfter;

    StubImageSite() {
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        server.createContext("/", exchange -> {
            boolean fail = requests.incrementAndGet() > failAfter;
            byte[] response = body;
            exchange.sendResponseHeaders(fail ? 503 : status, response.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(response);
            }
        });
        reset();
        server.start();
    }

    String url() {
        return "http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort();
    }

    /** A tiny "JPEG": the right first bytes plus a number that makes each response unique. */
    static byte[] jpeg(int number) {
        return new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) number};
    }

    void reset() {
        respondWith(200, jpeg(1));
        failAfter = Integer.MAX_VALUE;
        requests.set(0);
    }

    void respondWith(int status, byte[] body) {
        this.status = status;
        this.body = body;
    }

    void failAfter(int successfulRequests) {
        this.failAfter = successfulRequests;
    }
}
