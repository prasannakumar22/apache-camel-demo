package com.rxcom.demo.controller;

import com.example.LogBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestController {
    //private static final Logger log = LoggerFactory.getLogger(TestController.class);
    @GetMapping("/test")
    public void getMappingTest(){
      LogBuilder.info("Processing order")
                .field("orderId", "ORD-789")
                .field("userId", "USR-456")
                .log();
    }

    @GetMapping("/test1")
    public String test(){
      //  log.info("test1");
        return "test ";
    }

}
