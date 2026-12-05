// ========================================
// 1. GLOBAL VARIABLES
// ========================================

const startButton = document.getElementById("start");
const stopButton = document.getElementById("stop");

const status = document.getElementById("status");
const video = document.getElementById("receiver");

let peerConnection = null;
let socket = null;

let pendingCandidates = [];


// ========================================
// 2. INITIALIZE WEBRTC
// ========================================

function initializeConnection() {

    console.log("Initializing WebRTC...");

    peerConnection = new RTCPeerConnection();

    // We only want to receive video
    peerConnection.addTransceiver("video", {
        direction: "recvonly"
    });

    // Handle incoming video track
    peerConnection.ontrack = (event) => {

        console.log("Remote track received:", event.track.kind);

        if (event.track.kind === "video") {

            video.srcObject = event.streams[0]
                ?? new MediaStream([event.track]);

            video.play().catch(error => {

                if (error.name !== "AbortError") {
                    console.error("Video playback failed:", error);
                }

            });


        }
    };

    // Monitor WebRTC connection
    peerConnection.onconnectionstatechange = () => {

        const state = peerConnection.connectionState;

        console.log("Connection state:", state);

        status.textContent = `WebRTC: ${state}`;

    };

    // Monitor ICE connection
    peerConnection.oniceconnectionstatechange = () => {

        console.log(
            "ICE connection state:",
            peerConnection.iceConnectionState
        );

    };

    // Send browser ICE candidates to Java
    peerConnection.onicecandidate = (event) => {

        if (event.candidate && socket?.readyState === WebSocket.OPEN) {

            socket.send(JSON.stringify(event.candidate));

            console.log("Browser -> Java: ICE candidate");

        }
    };
}


// ========================================
// 3. HANDLE SIGNALING MESSAGES
// ========================================

async function handleSignalingMessage(event) {

    const message = JSON.parse(event.data);

    console.log("Received signaling message:", message);

    // Java SDP OFFER
    if (message.type === "offer") {

        console.log("Received SDP Offer!");

        await peerConnection.setRemoteDescription(message);

        // Apply previously received ICE candidates
        for (const candidate of pendingCandidates) {

            await peerConnection.addIceCandidate(candidate);

        }

        pendingCandidates = [];

        // Create SDP ANSWER
        const answer = await peerConnection.createAnswer();

        await peerConnection.setLocalDescription(answer);

        // Send answer to Java
        socket.send(
            JSON.stringify(peerConnection.localDescription)
        );

        console.log("SDP Answer sent!");

    }

    // Java ICE CANDIDATE
    else if (message.candidate) {

        if (peerConnection.remoteDescription) {

            await peerConnection.addIceCandidate(message);

        } else {

            pendingCandidates.push(message);

        }

    }
}


// ========================================
// 4. START CONNECTION
// ========================================

async function startConnection() {

    if (socket || peerConnection) {
        console.warn("Connection already initialized.");
        return;
    }

    try {

        pendingCandidates = [];

        status.textContent = "Connecting...";

        initializeConnection();

        const protocol = location.protocol === "https:"
            ? "wss:"
            : "ws:";

        socket = new WebSocket(
            `${protocol}//${location.host}/ws/webrtc`
        );

        socket.onmessage = event => {

            handleSignalingMessage(event).catch(error => {

                console.error("Signaling error:", error);

                status.textContent = "Signaling failed!";

            });

        };

        socket.onclose = () => {

            console.log("WebSocket disconnected");

        };

        socket.onerror = error => {

            console.error("WebSocket error:", error);

        };

        // Wait for WebSocket connection
        await new Promise((resolve, reject) => {

            socket.onopen = resolve;

            socket.onerror = reject;

        });

        console.log("WebSocket connected!");

        status.textContent = "Waiting for Java SDP Offer...";

    } catch (error) {

        console.error("Connection error:", error);

        status.textContent = "Connection failed!";

        stopConnection();

    }
}


// ========================================
// 5. STOP CONNECTION
// ========================================

function stopConnection() {

    console.log("Stopping WebRTC...");

    if (peerConnection) {
        peerConnection.close();
        peerConnection = null;
    }

    if (socket) {
        socket.close();
        socket = null;
    }

    pendingCandidates = [];

    video.pause();
    video.srcObject = null;

    status.textContent = "Disconnected";
}



// ========================================
// 6. EVENT LISTENERS
// ========================================

startButton.addEventListener("click", startConnection);

stopButton.addEventListener("click", stopConnection);

console.log("WebRTC client loaded!");
