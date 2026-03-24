package com.edu.parcialarep.core.Controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;


@RestController
@RequestMapping("/api/proxy-rest")
public class MathProxyRestClient {

    private String ACTIVE_SERVER = System.getenv("MAIN_SERVER_PORT");


    private String PASSIVE_SERVER = System.getenv("PASSIVE_SERVER_PORT");

    private String active_server = ACTIVE_SERVER;

    private final RestClient restClient = RestClient.create();

    @GetMapping("/sum")
    public ResponseEntity<?> sumTwoNumbers(@RequestParam Long firstNum, @RequestParam Long secondNum) {
        String path = "/api/math/sum?firstNum=" + firstNum + "&secondNum=" + secondNum;
        String result = callServer(active_server + path);
        if (result == null) {
              switchServer();
              result = callServer(active_server + path);
        }

        if (result == null) {
              return ResponseEntity.internalServerError().body(Map.of("msg", "Both servers are down"));
        }

         return ResponseEntity.ok(Map.of(
              "result", result,
              "server", active_server
          ));
    }
    

    private String callServer(String url) {
        try {
            return restClient
                    .get()
                    .uri(url)
                    .retrieve()
                    .body(String.class);
        } catch (Exception e) {
            return null;
        }
    }

    private void switchServer(){
        if (active_server.equals(ACTIVE_SERVER)) {
            active_server = PASSIVE_SERVER;
        } else {
            active_server = ACTIVE_SERVER;
        }
    }

}
