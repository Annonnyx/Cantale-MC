package fr.cantale.plugin.discord.host;

import java.util.Set;
import java.util.UUID;
import java.util.function.LongConsumer;

/** Instantané de royaume. La confirmation SQL peut aussi actualiser le cache Paper. */
public final class DiscordFaction {
    private final int id;
    private final String name;
    private volatile long role;
    private final Set<UUID> members;
    private final LongConsumer onRole;

    public DiscordFaction(int id, String name, long role, Set<UUID> members) {
        this(id, name, role, members, ignored -> {});
    }

    public DiscordFaction(int id, String name, long role, Set<UUID> members, LongConsumer onRole) {
        this.id = id;
        this.name = name;
        this.role = role;
        this.members = Set.copyOf(members);
        this.onRole = onRole;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public Set<UUID> getMembers() { return members; }
    public long getDiscordRoleId() { return role; }
    public void setDiscordRoleId(long id) { role = id; onRole.accept(id); }
}
