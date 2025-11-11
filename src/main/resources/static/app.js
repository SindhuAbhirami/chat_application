// This app.js expects an HTML structure that uses jQuery and has elements with IDs like:
// #connect, #disconnect, #message, #send, #messages, #chatBox
// For a quick start, index.html is self-contained.

const stompClient = new StompJs.Client({
  brokerURL: 'ws://localhost:8080/chat-websocket' // Ensure this matches your WebSocketConfig endpoint
});

stompClient.onConnect = (frame) => {
  setConnected(true);
  console.log('Connected: ' + frame);
  stompClient.subscribe('/topic/messages', (msg) => {
    // Assuming the message body for this client expects a 'content' field
    // Your Java ChatMessage has 'from' and 'text'. You might need to adjust.
    const messageBody = JSON.parse(msg.body);
    showMessage(`${messageBody.from}: ${messageBody.text}`); // Adjusted to match ChatMessage structure
  });
};

stompClient.onWebSocketError = (error) => {
  console.error('WebSocket error: ', error);
};

stompClient.onStompError = (frame) => {
  console.error('Broker error: ' + frame.headers['message']);
  // Handle STOMP protocol errors
};

function setConnected(connected) {
  // These jQuery selectors assume specific IDs in your HTML
  $("#connect").prop("disabled", connected);
  $("#disconnect").prop("disabled", !connected);
  $("#chatBox").toggle(connected); // Assuming a div with id="chatBox" for the chat interface
  $("#messages").html(""); // Clear messages on connect/disconnect
}

function connect() {
  stompClient.activate(); // Activate the STOMP client to connect
}

function disconnect() {
  stompClient.deactivate(); // Deactivate to close connection
  setConnected(false);
  console.log("Disconnected");
}

function sendMessage() {
  const from = $("#from").val(); // Assuming a #from input for the name
  const text = $("#message").val(); // Assuming a #message input for the message text
  if (text.trim() === "" || from.trim() === "") {
      alert("Please enter your name and a message.");
      return;
  }
  stompClient.publish({
    destination: "/app/sendMessage", // This must match @MessageMapping in ChatController
    body: JSON.stringify({'from': from, 'text': text}) // Match ChatMessage structure
  });
  $("#message").val(""); // Clear message input
}

function showMessage(message) {
  // Appends to a table. You'd need a <table> and <tbody> with id="messages" for this.
  $("#messages").append("<tr><td>" + message + "</td></tr>");
}

// jQuery document ready function to attach event listeners
$(function () {
  $("form").on('submit', (e) => e.preventDefault()); // Prevent default form submission
  $("#connect").click(() => connect());
  $("#disconnect").click(() => disconnect());
  $("#send").click(() => sendMessage());
});