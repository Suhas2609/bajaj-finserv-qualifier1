package com.example.demo;

import java.util.Map;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.HttpClientErrorException;

@Service
public class WebflowService {

    private final RestTemplate restTemplate = new RestTemplate();

    @SuppressWarnings("unchecked")
    public void execute() {
        try {
            String requestUrl = "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";
            HttpHeaders requestHeaders = new HttpHeaders();
            requestHeaders.setContentType(MediaType.APPLICATION_JSON);

            Map<String, String> requestBody = Map.of(
                "name", "Suhas",
                "regNo", "1250",
                "email", "suhas26092004@gmail.com"
            );

            HttpEntity<Map<String, String>> requestEntity = new HttpEntity<>(requestBody, requestHeaders);
            ResponseEntity<Map> response = restTemplate.postForEntity(requestUrl, requestEntity, Map.class);

            Map<String, Object> responseBody = (Map<String, Object>) response.getBody();
            String webhookUrl = (String) responseBody.get("webhook");
            String accessToken = (String) responseBody.get("accessToken");

            if (webhookUrl == null || accessToken == null) {
                throw new RuntimeException("Webhook URL or Access Token not received in response");
            }

            String regNo = requestBody.get("regNo");
            String lastTwoStr = regNo.substring(regNo.length() - 2);
            int lastTwo = Integer.parseInt(lastTwoStr);

            String finalQuery;
            if (lastTwo % 2 == 1) {
                finalQuery = solveQuestion1();
            } else {
                finalQuery = solveQuestion2();
            }

            submitSqlSolution(webhookUrl, accessToken, finalQuery);

        } catch (HttpClientErrorException e) {
            System.err.println("HTTP Error: " + e.getStatusCode() + " - " + e.getResponseBodyAsString());
        } catch (Exception e) {
            System.err.println("Error during execution: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private String solveQuestion1() {
        return "SELECT * FROM EXAMPLE_TABLE;";
    }

    private String solveQuestion2() {
        return "SELECT " +
            "e1.EMP_ID, " +
            "e1.FIRST_NAME, " +
            "e1.LAST_NAME, " +
            "d.DEPARTMENT_NAME, " +
            "(SELECT COUNT(*) FROM EMPLOYEE e2 WHERE e2.DEPARTMENT = e1.DEPARTMENT AND e2.DOB > e1.DOB) AS YOUNGER_EMPLOYEES_COUNT " +
            "FROM EMPLOYEE e1 " +
            "JOIN DEPARTMENT d ON e1.DEPARTMENT = d.DEPARTMENT_ID " +
            "ORDER BY e1.EMP_ID DESC;";
    }

    private void submitSqlSolution(String url, String token, String query) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + token);

            Map<String, String> body = Map.of("finalQuery", query);
            HttpEntity<Map<String, String>> entity = new HttpEntity<>(body, headers);

            ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);

        } catch (HttpClientErrorException e) {
            if (e.getStatusCode().value() == 401 || e.getStatusCode().value() == 403) {
                retrySubmissionWithoutBearer(url, token, query);
            }
        } catch (Exception e) {
            System.err.println("Error during submission: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void retrySubmissionWithoutBearer(String url, String token, String query) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", token);

            Map<String, String> body = Map.of("finalQuery", query);
            HttpEntity<Map<String, String>> entity = new HttpEntity<>(body, headers);

            restTemplate.postForEntity(url, entity, String.class);

        } catch (Exception e) {
            System.err.println("Retry submission also failed: " + e.getMessage());
        }
    }
}