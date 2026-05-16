package com.kanban.service;
import java.io.*;
import java.net.Socket;

public class TestClient {
    public static void main(String[] args) throws Exception {

        // Se connecter au serveur
        Socket socket = new Socket("localhost", 5000);
        BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        PrintWriter out = new PrintWriter(socket.getOutputStream(), true);

        System.out.println("✅ Connecté au serveur !");

        // ── TEST 1 : REGISTER ──
        String register = "{\"action\":\"REGISTER\",\"data\":{\"fullName\":\"Youssef Test\",\"email\":\"test@gmail.com\",\"password\":\"1234\"}}";
        out.println(register);
        System.out.println("REGISTER → " + in.readLine());

        // ── TEST 2 : LOGIN ──
        String login = "{\"action\":\"LOGIN\",\"data\":{\"email\":\"test@gmail.com\",\"password\":\"1234\"}}";
        out.println(login);
        System.out.println("LOGIN → " + in.readLine());

        // ── TEST 3 : CREATE_BOARD ──
        String board = "{\"action\":\"CREATE_BOARD\",\"data\":{\"title\":\"Mon Board\",\"description\":\"Test\",\"themeColor\":\"#3498db\",\"visibility\":\"PUBLIC\"}}";
        out.println(board);
        System.out.println("CREATE_BOARD → " + in.readLine());

        // ── TEST 4 : GET_BOARDS ──
        String getBoards = "{\"action\":\"GET_BOARDS\",\"data\":{}}";
        out.println(getBoards);
        System.out.println("GET_BOARDS → " + in.readLine());

        socket.close();
        System.out.println("🔌 Déconnecté");
    }
}