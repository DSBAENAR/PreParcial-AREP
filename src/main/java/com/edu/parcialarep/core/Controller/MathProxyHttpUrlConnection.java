package com.edu.parcialarep.core.Controller;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MathProxyHttpUrlConnection{

    public MathProxyHttpUrlConnection(){}


    private String ACTIVE_SERVER = System.getenv("MAIN_SERVER_PORT");


    private String PASSIVE_SERVER = System.getenv("PASSIVE_SERVER_PORT");

    private String active_server = ACTIVE_SERVER;

    @GetMapping("api/proxy/math/sum")
    ResponseEntity<?> sumNumsProxy(@RequestParam Long firstNum, @RequestParam Long secondNum){
        String base = "/api/math";
        String query = "?" + "firstNum="+ firstNum + "&" + "secondNum=" + secondNum;
        String function = "sum";
        String path = base + "/" + function + query ; 
        String result = callServer(active_server + path);

        if (result == null){
            switchServer();
            result = callServer(active_server + path);
        }

        if (result == null){
            return ResponseEntity.internalServerError().body(Map.of("msg","Both servers are down"));
        }

        return ResponseEntity.ok(Map.of(
            "result", result,
            "server", active_server
        ));
    }


    private String callServer(String urlString){
        try {
           
            URL url = new URL(urlString);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(3000);

            BufferedReader in = new BufferedReader(
                new InputStreamReader(connection.getInputStream()));
            String inputLine;
            StringBuffer response = new StringBuffer();
            
            while ((inputLine = in.readLine()) != null) {
                response.append(inputLine);
            }
            in.close();
            return response.toString();
        } catch (Exception e) {
           return null;
        }
    }
    private void switchServer(){
        if (active_server.equals(ACTIVE_SERVER)){
            active_server = PASSIVE_SERVER;
        }

        else{
            active_server = ACTIVE_SERVER;
        }
    }
}
