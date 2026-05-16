package com.kanban.service;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.kanban.handler.RequestHandler;
import com.kanban.model.Comment;
import com.kanban.model.Task;
import com.kanban.server.BoardBroadcaster;
import com.kanban.server.ClientHandler;
import com.kanban.util.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class TaskService {

    public String createTask(JsonObject data, ClientHandler client) {
        // ✅ Vérifier que le client est connecté
        if (client.getUserId() == -1) {
            return RequestHandler.error("Tu dois être connecté !");
        }

        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();

            Task task = new Task();
            task.setColumnId(data.get("columnId").getAsInt());
            task.setTitle(data.get("title").getAsString());
            task.setDescription(data.get("description").getAsString());
            task.setPriority(Task.Priority.valueOf(data.get("priority").getAsString()));
            task.setAssignedTo(data.get("assignedTo").getAsInt());
            task.setCreatedBy(client.getUserId());
            task.setDeadline(LocalDate.parse(data.get("deadline").getAsString()));
            task.setCreatedAt(LocalDateTime.now());

            session.persist(task);
            transaction.commit();

            int boardId = client.getCurrentBoardId();
            JsonObject broadcast = new JsonObject();
            broadcast.addProperty("type", "TASK_CREATED");
            broadcast.add("data", new Gson().toJsonTree(task));
            BoardBroadcaster.broadcast(boardId, broadcast.toString(), client);

            System.out.println("✅ Tâche créée : " + task.getTitle());
            return RequestHandler.success("Tâche créée", task);

        } catch (Exception e) {
            if (transaction != null && transaction.isActive()) transaction.rollback();
            System.err.println("❌ Erreur création tâche : " + e.getMessage());
            return RequestHandler.error("Erreur création tâche : " + e.getMessage());
        }
    }

    public String updateTask(JsonObject data, ClientHandler client) {
        // ✅ Vérifier que le client est connecté
        if (client.getUserId() == -1) {
            return RequestHandler.error("Tu dois être connecté !");
        }

        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();

            int taskId = data.get("taskId").getAsInt();
            Task task = session.get(Task.class, taskId);

            if (task == null) {
                return RequestHandler.error("Tâche introuvable");
            }

            task.setTitle(data.get("title").getAsString());
            task.setDescription(data.get("description").getAsString());
            task.setPriority(Task.Priority.valueOf(data.get("priority").getAsString()));
            task.setAssignedTo(data.get("assignedTo").getAsInt());
            task.setDeadline(LocalDate.parse(data.get("deadline").getAsString()));

            session.merge(task);
            transaction.commit();

            int boardId = client.getCurrentBoardId();
            JsonObject broadcast = new JsonObject();
            broadcast.addProperty("type", "TASK_UPDATED");
            broadcast.add("data", new Gson().toJsonTree(task));
            BoardBroadcaster.broadcast(boardId, broadcast.toString(), client);

            System.out.println("✅ Tâche mise à jour : " + task.getTitle());
            return RequestHandler.success("Tâche mise à jour", task);

        } catch (Exception e) {
            if (transaction != null && transaction.isActive()) transaction.rollback();
            System.err.println("❌ Erreur mise à jour tâche : " + e.getMessage());
            return RequestHandler.error("Erreur mise à jour tâche : " + e.getMessage());
        }
    }

    public String deleteTask(JsonObject data, ClientHandler client) {
        // ✅ Vérifier que le client est connecté
        if (client.getUserId() == -1) {
            return RequestHandler.error("Tu dois être connecté !");
        }

        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();

            int taskId = data.get("taskId").getAsInt();
            Task task = session.get(Task.class, taskId);

            if (task == null) {
                return RequestHandler.error("Tâche introuvable");
            }

            session.remove(task);
            transaction.commit();

            int boardId = client.getCurrentBoardId();
            JsonObject broadcast = new JsonObject();
            broadcast.addProperty("type", "TASK_DELETED");
            broadcast.addProperty("taskId", taskId);
            BoardBroadcaster.broadcast(boardId, broadcast.toString(), client);

            System.out.println("✅ Tâche supprimée : " + taskId);
            return RequestHandler.success("Tâche supprimée", null);

        } catch (Exception e) {
            if (transaction != null && transaction.isActive()) transaction.rollback();
            System.err.println("❌ Erreur suppression tâche : " + e.getMessage());
            return RequestHandler.error("Erreur suppression tâche : " + e.getMessage());
        }
    }

    public String moveTask(JsonObject data, ClientHandler client) {
        // ✅ Vérifier que le client est connecté
        if (client.getUserId() == -1) {
            return RequestHandler.error("Tu dois être connecté !");
        }

        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();

            int taskId = data.get("taskId").getAsInt();
            int targetColumnId = data.get("targetColumnId").getAsInt();

            Task task = session.get(Task.class, taskId);
            if (task == null) {
                return RequestHandler.error("Tâche introuvable");
            }

            int oldColumnId = task.getColumnId();
            task.setColumnId(targetColumnId);
            session.merge(task);
            transaction.commit();

            int boardId = client.getCurrentBoardId();
            JsonObject broadcast = new JsonObject();
            broadcast.addProperty("type", "TASK_MOVED");
            broadcast.addProperty("taskId", taskId);
            broadcast.addProperty("fromColumn", oldColumnId);
            broadcast.addProperty("toColumn", targetColumnId);
            BoardBroadcaster.broadcast(boardId, broadcast.toString(), client);

            System.out.println("✅ Tâche déplacée : " + taskId);
            return RequestHandler.success("Tâche déplacée", task);

        } catch (Exception e) {
            if (transaction != null && transaction.isActive()) transaction.rollback();
            System.err.println("❌ Erreur déplacement tâche : " + e.getMessage());
            return RequestHandler.error("Erreur déplacement tâche : " + e.getMessage());
        }
    }

    public String addComment(JsonObject data, ClientHandler client) {
        // ✅ Vérifier que le client est connecté
        if (client.getUserId() == -1) {
            return RequestHandler.error("Tu dois être connecté !");
        }

        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();

            Comment comment = new Comment();
            comment.setTaskId(data.get("taskId").getAsInt());
            comment.setUserId(client.getUserId());
            comment.setContent(data.get("content").getAsString());
            comment.setCreatedAt(LocalDateTime.now());

            session.persist(comment);
            transaction.commit();

            int boardId = client.getCurrentBoardId();
            JsonObject broadcast = new JsonObject();
            broadcast.addProperty("type", "COMMENT_ADDED");
            broadcast.add("data", new Gson().toJsonTree(comment));
            BoardBroadcaster.broadcast(boardId, broadcast.toString(), client);

            System.out.println("✅ Commentaire ajouté sur tâche : " + comment.getTaskId());
            return RequestHandler.success("Commentaire ajouté", comment);

        } catch (Exception e) {
            if (transaction != null && transaction.isActive()) transaction.rollback();
            System.err.println("❌ Erreur ajout commentaire : " + e.getMessage());
            return RequestHandler.error("Erreur ajout commentaire : " + e.getMessage());
        }
    }
}