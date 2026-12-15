package ru.krug.users;

public record Profile(int id, String login, String referralCode, Integer invitedById, String invitedByLogin) {
}
