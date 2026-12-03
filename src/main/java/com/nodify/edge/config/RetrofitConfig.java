package com.nodify.edge.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.nodify.edge.client.NodifyClient;

import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.jackson.JacksonConverterFactory;

@Configuration
public class RetrofitConfig {

     @Value("${nodify.url:http://localhost:9080/}")
    private String NODIFY_API_URI;

    @Bean
    public NodifyClient nodifyClient() {
        OkHttpClient okHttpClient = new OkHttpClient.Builder()
                .followRedirects(false) // Désactive les redirections automatiques
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(NODIFY_API_URI)
                .client(okHttpClient)
                .addConverterFactory(JacksonConverterFactory.create())
                .build();

        return retrofit.create(NodifyClient.class);
    }
}