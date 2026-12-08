# OVENQUILL Soulblade API

Добавьте JAR плагина как `compileOnly`-зависимость и укажите мягкую или обязательную зависимость в `plugin.yml` дополнения:

```yaml
depend: [OvenquillSoulblade]
```

## Получение API

```java
RegisteredServiceProvider<SoulbladeApi> registration =
    Bukkit.getServicesManager().getRegistration(SoulbladeApi.class);

if (registration == null) {
    throw new IllegalStateException("OvenquillSoulblade API недоступен");
}

SoulbladeApi api = registration.getProvider();
```

Быстрые методы `isSoulblade`, `getBladeId`, `getCachedKills`, `getLevel` и `getTitle` не обращаются к БД. Кеш убийств предназначен только для интерфейса. Для авторитетного состояния используйте асинхронный метод:

```java
api.getBlade(bladeId).thenAccept(snapshot ->
    snapshot.ifPresent(data -> getLogger().info("Kills: " + data.kills()))
);
```

Не вызывайте Bukkit API из callback фонового потока; вернитесь на главный поток через scheduler своего плагина.

## События

```java
@EventHandler
public void onKill(SoulbladeKillEvent event) {
    long kills = event.getTotalKills();
}

@EventHandler
public void onLevelUp(SoulbladeLevelUpEvent event) {
    int level = event.getNewLevel();
}

@EventHandler
public void onHead(SoulbladeHeadDropEvent event) {
    // Можно отменить выдачу либо заменить голову.
    // event.setCancelled(true);
    // event.setHead(customHead);
}
```

Все три события вызываются на главном потоке. `SoulbladeKillEvent` происходит только после подтверждённой транзакции. `SoulbladeHeadDropEvent` вызывается непосредственно перед фактическим появлением бонусной головы.
