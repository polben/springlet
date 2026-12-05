package com.basics.webrtc_server.webrtc;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;

import com.basics.webrtc_server.video.SyntheticVideoGenerator;

import dev.onvoid.webrtc.client.AudioMode;
import dev.onvoid.webrtc.client.CustomVideo;
import dev.onvoid.webrtc.client.Peer;
import dev.onvoid.webrtc.client.PeerOptions;
import dev.onvoid.webrtc.client.SignalMessage;
import dev.onvoid.webrtc.client.WebRtc;


@Component
public class WebRTCSignalingHandler extends TextWebSocketHandler {

    private final SyntheticVideoGenerator videoGenerator;

    private final ConcurrentMap<String, PeerSession> sessions =
            new ConcurrentHashMap<>();

    public WebRTCSignalingHandler(SyntheticVideoGenerator videoGenerator) {
        this.videoGenerator = videoGenerator;
    }


    // Holds everything belonging to one browser connection
    private static class PeerSession {

        WebRtc rtc;
        Peer peer;
        CustomVideo video;

        
    }


    // ========================================
    // 1. BROWSER CONNECTED
    // ========================================

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {

        System.out.println("WebSocket connected: " + session.getId());

        PeerSession state = new PeerSession();

        sessions.put(session.getId(), state);

        try {

            // Initialize WebRTC runtime
            state.rtc = WebRtc.builder()
                    .audio(AudioMode.HEADLESS)
                    .build();


            // Make WebSocket sends thread-safe
            WebSocketSession safeSession =
                    new ConcurrentWebSocketSessionDecorator(
                            session,
                            10000,
                            64 * 1024
                    );


            // Create Java PeerConnection
            state.peer = state.rtc.createPeer(
                    PeerOptions.builder()
                            .polite(true)
                            .signaling(message -> {

                                try {

                                    String json = message.toJson();

                                    safeSession.sendMessage(
                                            new TextMessage(json)
                                    );

                                    System.out.println(
                                            "Java -> Browser: " + message.type()
                                    );

                                } catch (IOException e) {

                                    e.printStackTrace();

                                }

                            })
                            .build()
            );


            // Create a video track WITHOUT sending frames
            state.video = state.rtc.media().customVideo("synthetic-video");

            state.peer.onStateChange(peerState ->
                    System.out.println("WebRTC state: " + peerState)
            );


            // Adding the track triggers automatic SDP negotiation
            state.peer.addTrack(state.video);


            System.out.println("Java PeerConnection initialized!");

        } catch (Exception e) {

            e.printStackTrace();

            closeSession(session.getId());

        }
    }


    // ========================================
    // 2. RECEIVE SIGNALING FROM BROWSER
    // ========================================

    @Override
    protected void handleTextMessage(
            WebSocketSession session,
            TextMessage message) {

        PeerSession state = sessions.get(session.getId());

        if (state == null || state.peer == null) {
            return;
        }

        try {

            SignalMessage signal =
                    SignalMessage.fromJson(message.getPayload());

            System.out.println(
                    "Browser -> Java: " + signal.type()
            );

            state.peer.signal(signal);

        } catch (Exception e) {

            e.printStackTrace();

        }
    }


    // ========================================
    // 3. BROWSER DISCONNECTED
    // ========================================

    @Override
    public void afterConnectionClosed(
            WebSocketSession session,
            CloseStatus status) {

        System.out.println("WebSocket disconnected: " + session.getId());

        closeSession(session.getId());
    }


    // ========================================
    // 4. CLEANUP
    // ========================================

    private void closeSession(String id) {

        PeerSession state = sessions.remove(id);

        if (state == null) {
            return;
        }

        if (state.peer != null) {
            state.peer.close();
        }

        if (state.rtc != null) {
            state.rtc.close();
        }

        System.out.println("WebRTC session cleaned up: " + id);
    }

}
