package com.apache_camel.apache_camel_demo.config;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

//@Component
public class FileDownloadRoute extends RouteBuilder {

    @Override
    public void configure() throws Exception {
        restConfiguration()
                .component("servlet")
                .port(8080)
                .contextPath("/");

        // Timer route that triggers every 30 seconds
        from("timer:downloadTrigger?period=30000")
                .setHeader("CamelHttpMethod", constant("GET"))
                .setHeader("User-Agent", constant("Mozilla/5.0"))
                .to("https://httpbin.org/bytes/1024?seed=12345")
                .to("file:downloads?fileName=downloaded-file-${date:now:yyyyMMdd-HHmmss}.bin")
                .log("Downloaded file: ${header.CamelFileName}")
                .log("File size: ${header.CamelFileLength} bytes");

        // Simple REST endpoint to trigger downloads manually
        from("rest:get:/download")
                .setHeader("CamelHttpMethod", constant("GET"))
                .setHeader("User-Agent", constant("Mozilla/5.0"))
                .to("https://httpbin.org/bytes/1024?seed=12345")
                .to("file:downloads?fileName=manual-download-${date:now:yyyyMMdd-HHmmss}.bin")
                .setBody(simple("File downloaded successfully at ${date:now:yyyy-MM-dd HH:mm:ss}"));
    }
}
