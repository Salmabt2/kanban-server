package com.kanban.handler;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.kanban.server.ClientHandler;
import com.kanban.service.UserService;
import com.kanban.service.BoardService;
import com.kanban.service.TaskService;
import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import java.time.LocalDate;
import java.time.LocalDateTime;
public class RequestHandler {

    private static final Gson gson = new GsonBuilder()
            .registerTypeAdapter(LocalDateTime.class, (JsonSerializer<LocalDateTime>)
                    (src, typeOfSrc, context) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(LocalDateTime.class, (JsonDeserializer<LocalDateTime>)
                    (json, typeOfT, context) -> LocalDateTime.parse(json.getAsString()))
            .registerTypeAdapter(LocalDate.class, (JsonSerializer<LocalDate>)
                    (src, typeOfSrc, context) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(LocalDate.class, (JsonDeserializer<LocalDate>)
                    (json, typeOfT, context) -> LocalDate.parse(json.getAsString()))
            .create();
    private static final UserService userService = new UserService();
    private static final BoardService boardService = new BoardService();
    private static final TaskService taskService = new TaskService();

    public static String handle(String message, ClientHandler client) {
        try {
            JsonObject request = gson.fromJson(message, JsonObject.class);
            String action = request.get("action").getAsString();
            JsonObject data = request.has("data") ? request.getAsJsonObject("data") : new JsonObject();

            System.out.println("⚙️ Action reçue : " + action);

            switch (action) {
                case "REGISTER":
                    return userService.register(data);
                case "LOGIN":
                    return userService.login(data, client);
                case "CREATE_BOARD":
                    return boardService.createBoard(data, client);
                case "GET_BOARDS":
                    return boardService.getBoards(client);
                case "INVITE_MEMBER":
                    return boardService.inviteMember(data, client);
                case "CREATE_TASK":
                    return taskService.createTask(data, client);
                case "UPDATE_TASK":
                    return taskService.updateTask(data, client);
                case "DELETE_TASK":
                    return taskService.deleteTask(data, client);
                case "MOVE_TASK":
                    return taskService.moveTask(data, client);
                case "ADD_COMMENT":
                    return taskService.addComment(data, client);
                default:
                    return error("Action inconnue : " + action);
            }

        } catch (Exception e) {
            System.err.println("❌ Erreur traitement requête : " + e.getMessage());
            return error("Erreur serveur : " + e.getMessage());
        }
    }

    // Réponse succès
    public static String success(String message, Object data) {
        JsonObject response = new JsonObject();
        response.addProperty("status", "OK");
        response.addProperty("message", message);
        if (data != null) {
            response.add("data", gson.toJsonTree(data));
        }
        return gson.toJson(response);
    }

    // Réponse erreur
    public static String error(String message) {
        JsonObject response = new JsonObject();
        response.addProperty("status", "ERROR");
        response.addProperty("message", message);
        return gson.toJson(response);
    }
}