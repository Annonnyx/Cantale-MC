package fr.cantale.plugin.cache;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.config.SecretResolver;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;
import redis.clients.jedis.JedisPubSub;

import java.time.Duration;
import java.util.function.BiConsumer;
import java.util.concurrent.atomic.AtomicBoolean;

public class RedisCache {

    private static final long PUBSUB_RETRY_MS = 5_000L;
    private static final long PUBSUB_JOIN_MS = 3_000L;

    private final CantalePlugin plugin;
    private JedisPool jedisPool;
    private volatile boolean enabled;
    private final AtomicBoolean pubSubRunning = new AtomicBoolean();
    private volatile Thread pubSubThread;
    private volatile JedisPubSub pubSub;
    private volatile redis.clients.jedis.Connection subscribedConnection;
    private volatile BiConsumer<String, String> pubSubHandler;

    public RedisCache(CantalePlugin plugin) {
        this.plugin = plugin;
        this.enabled = false;
    }

    /**
     * Initialise la connexion Redis
     */
    public void init() {
        SecretResolver secrets = SecretResolver.system(message -> plugin.getLogger().warning(message));
        String host = secrets.firstUsable("CANTALE_REDIS_HOST", "redis.host", false,
                plugin.getConfig().getString("redis.host", "localhost"));
        if (host.isEmpty()) {
            host = "localhost";
        }
        int port = plugin.getConfig().getInt("redis.port", 6379);
        String portEnv = System.getenv("CANTALE_REDIS_PORT");
        if (portEnv != null && !portEnv.isBlank()) {
            try {
                int parsed = Integer.parseInt(portEnv.trim());
                if (parsed > 0 && parsed <= 65535) {
                    port = parsed;
                }
            } catch (NumberFormatException e) {
                plugin.getLogger().warning("[Config] CANTALE_REDIS_PORT illisible, repli sur redis.port.");
            }
        }
        String password = secrets.firstUsable("CANTALE_REDIS_PASSWORD", "redis.password", false,
                plugin.getConfig().getString("redis.password", ""));
        if (password.isEmpty()) {
            password = null;
        }

        try {
            JedisPoolConfig poolConfig = new JedisPoolConfig();
            poolConfig.setMaxTotal(20);
            poolConfig.setMaxIdle(10);
            poolConfig.setMinIdle(0);
            poolConfig.setMaxWait(Duration.ofSeconds(2));
            poolConfig.setTestOnBorrow(true);
            poolConfig.setTestWhileIdle(true);
            poolConfig.setMinEvictableIdleTimeMillis(Duration.ofSeconds(60).toMillis());

            if (password != null && !password.isEmpty()) {
                jedisPool = new JedisPool(poolConfig, host, port, 2000, password);
            } else {
                jedisPool = new JedisPool(poolConfig, host, port);
            }

            // Le worker Pub/Sub vérifie la connexion hors du thread Paper.
        } catch (Exception e) {
            plugin.getLogger().warning("[Redis] Initialisation impossible : " + safeMessage(e));
        }
    }

    /**
     * Met une valeur dans le cache
     */
    public void set(String key, String value) {
        if (!enabled || jedisPool == null) return;
        
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.set(key, value);
        } catch (Exception e) {
            plugin.getLogger().warning("Erreur Redis set : " + e.getMessage());
        }
    }

    /**
     * Met une valeur avec TTL (en secondes)
     */
    public void setex(String key, int seconds, String value) {
        if (!enabled || jedisPool == null) return;
        
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.setex(key, seconds, value);
        } catch (Exception e) {
            plugin.getLogger().warning("Erreur Redis setex : " + e.getMessage());
        }
    }

    /**
     * Récupère une valeur du cache
     */
    public String get(String key) {
        if (!enabled || jedisPool == null) return null;
        
        try (Jedis jedis = jedisPool.getResource()) {
            return jedis.get(key);
        } catch (Exception e) {
            plugin.getLogger().warning("Erreur Redis get : " + e.getMessage());
            return null;
        }
    }

    /**
     * Supprime une clé du cache
     */
    public void del(String key) {
        if (!enabled || jedisPool == null) return;
        
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.del(key);
        } catch (Exception e) {
            plugin.getLogger().warning("Erreur Redis del : " + e.getMessage());
        }
    }

    /**
     * Vérifie si une clé existe
     */
    public boolean exists(String key) {
        if (!enabled || jedisPool == null) return false;
        
        try (Jedis jedis = jedisPool.getResource()) {
            return jedis.exists(key);
        } catch (Exception e) {
            plugin.getLogger().warning("Erreur Redis exists : " + e.getMessage());
            return false;
        }
    }

    /**
     * Incrémente une valeur
     */
    public long incr(String key) {
        if (!enabled || jedisPool == null) return -1;
        
        try (Jedis jedis = jedisPool.getResource()) {
            return jedis.incr(key);
        } catch (Exception e) {
            plugin.getLogger().warning("Erreur Redis incr : " + e.getMessage());
            return -1;
        }
    }

    /**
     * Décrémente une valeur
     */
    public long decr(String key) {
        if (!enabled || jedisPool == null) return -1;
        
        try (Jedis jedis = jedisPool.getResource()) {
            return jedis.decr(key);
        } catch (Exception e) {
            plugin.getLogger().warning("Erreur Redis decr : " + e.getMessage());
            return -1;
        }
    }

    /**
     * Publie sur un canal déjà connu. N'écrit aucun secret.
     */
    public void publish(String channel, String message) {
        if (!enabled || jedisPool == null || channel == null || message == null) {
            return;
        }
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.publish(channel, message);
        } catch (Exception e) {
            plugin.getLogger().warning("[Redis] Publication impossible sur " + channel + " : " + safeMessage(e));
        }
    }

    /**
     * Worker bloquant Jedis sur {@link RedisChannels#SUBSCRIPTIONS}.
     * Une panne au démarrage suit le même cycle de reprise qu’une coupure en jeu.
     */
    public void startPubSub(BiConsumer<String, String> handler) {
        this.pubSubHandler = handler;
        if (jedisPool == null) {
            plugin.getLogger().warning("[Redis] Relais web inactifs, pool indisponible.");
            return;
        }
        if (!pubSubRunning.compareAndSet(false, true)) {
            return;
        }
        Thread thread = new Thread(this::pubSubLoop, "cantale-redis-pubsub");
        thread.setDaemon(true);
        this.pubSubThread = thread;
        thread.start();
    }

    private void pubSubLoop() {
        int failures = 0;
        while (pubSubRunning.get() && !Thread.currentThread().isInterrupted()) {
            JedisPubSub subscription = new JedisPubSub() {
                @Override
                public void onSubscribe(String channel, int count) {
                    if (!pubSubRunning.get()) {
                        unsubscribe();
                    } else if (count == RedisChannels.SUBSCRIPTIONS.length) {
                        enabled = true;
                        plugin.getLogger().info("[Redis] Pub/Sub abonné : " + String.join(", ", RedisChannels.SUBSCRIPTIONS));
                    }
                }

                @Override
                public void onMessage(String channel, String message) {
                    BiConsumer<String, String> handler = pubSubHandler;
                    if (handler == null) {
                        return;
                    }
                    try {
                        handler.accept(channel, message);
                    } catch (Exception e) {
                        plugin.getLogger().warning("[Redis] Message " + channel + " ignoré : " + safeMessage(e));
                    }
                }
            };
            this.pubSub = subscription;
            try (Jedis jedis = jedisPool.getResource()) {
                subscribedConnection = jedis.getConnection();
                if (!pubSubRunning.get()) {
                    break;
                }
                jedis.subscribe(subscription, RedisChannels.SUBSCRIPTIONS);
            } catch (Exception e) {
                if (!pubSubRunning.get()) {
                    break;
                }
                if (enabled) {
                    failures = 0;
                }
                enabled = false;
                if (failures++ % 12 == 0) {
                    plugin.getLogger().warning("[Redis] Relais web inactifs : " + safeMessage(e)
                            + " — nouvelle tentative toutes les 5 s.");
                }
                if (!sleepRetry()) {
                    break;
                }
            } finally {
                enabled = false;
                subscribedConnection = null;
                this.pubSub = null;
            }
        }
    }

    private boolean sleepRetry() {
        try {
            Thread.sleep(PUBSUB_RETRY_MS);
            return pubSubRunning.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    public void stopPubSub() {
        pubSubRunning.set(false);
        JedisPubSub subscription = this.pubSub;
        if (subscription != null) {
            try {
                subscription.unsubscribe();
            } catch (Exception ignored) {
                // La fermeture de socket ci-dessous débloque subscribe().
            }
        }
        enabled = false;
        Thread thread = pubSubThread;
        if (thread != null && thread != Thread.currentThread()) {
            // Le worker reste seul propriétaire du prêt Jedis. Ne jamais le rendre deux fois.
            var connection = subscribedConnection;
            if (connection != null && (subscription == null || !subscription.isSubscribed())) {
                try {
                    connection.disconnect();
                } catch (RuntimeException ignored) {
                    // Déjà fermé par le worker.
                }
            }
            thread.interrupt();
            try {
                thread.join(PUBSUB_JOIN_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            if (thread.isAlive()) {
                plugin.getLogger().warning("[Redis] Le thread Pub/Sub n'a pas terminé dans les 3 s.");
            }
        }
        pubSubThread = null;
    }

    private static String safeMessage(Exception e) {
        String message = e.getMessage();
        if (message == null || message.isBlank()) {
            return e.getClass().getSimpleName();
        }
        String lower = message.toLowerCase();
        if (lower.contains("password") || lower.contains("auth")) {
            return e.getClass().getSimpleName();
        }
        return message;
    }

    /**
     * Arrête l'abonnement puis ferme le pool. Aucun thread Pub/Sub ne doit survivre.
     */
    public void shutdown() {
        stopPubSub();
        if (jedisPool != null) {
            jedisPool.close();
            jedisPool = null;
            enabled = false;
            plugin.getLogger().info("Redis déconnecté.");
        }
    }

    public boolean isEnabled() {
        return enabled;
    }
}
