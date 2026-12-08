package io.github.kirillrublevsky.soulblade.command;

import io.github.kirillrublevsky.soulblade.crafting.SecretCraftingManager;
import io.github.kirillrublevsky.soulblade.item.SoulbladeItemFactory;
import io.github.kirillrublevsky.soulblade.level.LevelingManager;
import io.github.kirillrublevsky.soulblade.storage.SoulbladeStorage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.*;

public final class SoulbladeCommand implements CommandExecutor, TabCompleter {
    private final Plugin plugin; private final SoulbladeItemFactory items; private final SoulbladeStorage storage; private final LevelingManager leveling; private final SecretCraftingManager crafting;
    public SoulbladeCommand(Plugin plugin,SoulbladeItemFactory items,SoulbladeStorage storage,LevelingManager leveling,SecretCraftingManager crafting){this.plugin=plugin;this.items=items;this.storage=storage;this.leveling=leveling;this.crafting=crafting;}
    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args){
        String sub=args.length==0?"info":args[0].toLowerCase(Locale.ROOT);
        if(sub.equals("recipe")){if(!sender.hasPermission("ovenquill.soulblade.recipe.admin"))return denied(sender);sender.sendMessage(Component.text("Сердце: BNB / IAI / BNB; Клинок: BNB / IHI / BSD",NamedTextColor.LIGHT_PURPLE));return true;}
        if(sub.equals("performance")){if(!sender.hasPermission("ovenquill.soulblade.performance"))return denied(sender);sender.sendMessage("Storage: active="+storage.activeOperations()+", queue="+storage.queueSize()+", completed="+storage.completedOperations()+", rejected="+storage.rejectedOperations());return true;}
        if(sub.equals("diagnose")){if(!sender.hasPermission("ovenquill.soulblade.diagnose"))return denied(sender);sender.sendMessage("SecretCrafting: "+crafting.diagnostics());return true;}
        if(sub.equals("admin"))return admin(sender,Arrays.copyOfRange(args,1,args.length));
        if(!(sender instanceof Player p)){sender.sendMessage("Только для игрока");return true;}
        Optional<UUID> id=items.bladeId(p.getInventory().getItemInMainHand());if(id.isEmpty()){p.sendMessage(Component.text("Возьмите подлинный Клинок душ в руку.",NamedTextColor.RED));return true;}
        storage.get(id.get()).whenComplete((data,error)->sync(()->{if(error!=null||data.isEmpty()){p.sendMessage(Component.text("Запись меча не найдена.",NamedTextColor.RED));return;}var b=data.get();p.sendMessage(Component.text("Клинок "+b.id()+" — уровень "+leveling.level(b.kills())+", убийств: "+b.kills(),NamedTextColor.AQUA));p.sendMessage(Component.text("Создатель: "+b.creatorName()+", создан: "+b.createdAt(),NamedTextColor.GRAY));}));return true;
    }
    private boolean admin(CommandSender s,String[] a){if(!s.hasPermission("ovenquill.soulblade.admin"))return denied(s);if(a.length==0){s.sendMessage("/soulblade admin give|givemax|recover|setkills|setlevel|inspect|validate|stats|reload");return true;}
        String op=a[0].toLowerCase(Locale.ROOT);
        if(op.equals("give")&&a.length>=2){Player target=Bukkit.getPlayerExact(a[1]);if(target==null){s.sendMessage("Игрок не найден");return true;}UUID id=UUID.randomUUID();storage.create(id,target.getUniqueId(),target.getName()).whenComplete((d,e)->sync(()->{if(e!=null)s.sendMessage("Ошибка БД: "+e.getMessage());else{target.getInventory().addItem(items.createBlade(id,0));s.sendMessage("Клинок выдан: "+id);}}));return true;}
        if(op.equals("givemax")&&a.length>=2){Player target=Bukkit.getPlayerExact(a[1]);if(target==null){s.sendMessage("Игрок не найден");return true;}UUID id=UUID.randomUUID();long kills=LevelingManager.KILLS_TO_MAX;storage.create(id,target.getUniqueId(),target.getName(),kills).whenComplete((d,e)->sync(()->{if(e!=null)s.sendMessage("Ошибка БД: "+e.getMessage());else{var leftovers=target.getInventory().addItem(items.createBlade(id,kills));leftovers.values().forEach(item->target.getWorld().dropItemNaturally(target.getLocation(),item));s.sendMessage("Выдан Клинок душ максимального уровня: "+id);}}));return true;}
        if(op.equals("recover")&&a.length>=2)return recover(s,a[1]);
        if(op.equals("stats")){storage.countBlades().whenComplete((n,e)->sync(()->s.sendMessage(e==null?"Зарегистрировано мечей: "+n:"Ошибка: "+e.getMessage())));return true;}
        if(op.equals("reload")){plugin.reloadConfig();s.sendMessage("Конфигурация перечитана. Параметры подключения применятся после рестарта.");return true;}
        if(!(s instanceof Player p)){s.sendMessage("Для этой операции нужен игрок с мечом в руке");return true;}ItemStack held=p.getInventory().getItemInMainHand();Optional<UUID> id=items.bladeId(held);if(id.isEmpty()){s.sendMessage("Возьмите Клинок душ");return true;}
        if(op.equals("validate")){storage.get(id.get()).whenComplete((d,e)->sync(()->s.sendMessage(e==null&&d.isPresent()?"Подпись и запись БД действительны":"Проверка не пройдена")));return true;}
        if(op.equals("inspect")){long cached=items.cachedKills(held);storage.get(id.get()).whenComplete((d,e)->sync(()->{if(e!=null||d.isEmpty())s.sendMessage("Запись БД не найдена: "+(e==null?"unknown":e.getMessage()));else{s.sendMessage("UUID: "+id.get());s.sendMessage("Статус: "+d.get().status());s.sendMessage("Поглощено душ в БД: "+d.get().kills());s.sendMessage("Поглощено душ в предмете: "+cached);s.sendMessage("Revision: "+d.get().revision());}}));return true;}
        if((op.equals("setkills")||op.equals("setlevel"))&&a.length>=2){try{long kills=op.equals("setlevel")?leveling.threshold(Integer.parseInt(a[1])):Long.parseLong(a[1]);if(kills<0)throw new NumberFormatException();int slot=p.getInventory().getHeldItemSlot();storage.setKills(id.get(),kills).whenComplete((d,e)->sync(()->{if(e!=null)s.sendMessage("Ошибка: "+e.getMessage());else{ItemStack current=p.getInventory().getItem(slot);if(items.bladeId(current).filter(id.get()::equals).isPresent()){items.update(current,d.kills());p.getInventory().setItem(slot,current);}s.sendMessage("Убийства: "+d.kills()+", уровень: "+leveling.level(d.kills()));}}));}catch(Exception e){s.sendMessage("Некорректное значение");}return true;}
        return onCommand(s,null,"",new String[]{"info"});
    }
    private boolean recover(CommandSender sender,String playerName){
        if(!sender.hasPermission("ovenquill.soulblade.recover"))return denied(sender);
        Player target=Bukkit.getOnlinePlayers().stream().filter(p->p.getName().equalsIgnoreCase(playerName)).findFirst().orElse(null);
        if(target==null){sender.sendMessage("Игрок должен находиться на сервере для безопасного восстановления.");return true;}
        storage.findActiveByOwnerName(target.getName()).whenComplete((matches,error)->sync(()->{
            if(error!=null){sender.sendMessage("Ошибка поиска: "+error.getMessage());return;}
            if(matches.isEmpty()){sender.sendMessage("Активный клинок игрока "+target.getName()+" не найден.");return;}
            if(matches.size()>1){sender.sendMessage("Найдено несколько активных клинков ("+matches.size()+"). Восстановление по нику отменено.");matches.forEach(b->sender.sendMessage("- "+b.id()+" | убийств: "+b.kills()));return;}
            UUID oldId=matches.getFirst().id();
            if(isBladeOnline(oldId)){sender.sendMessage("Меч "+oldId+" уже найден в онлайн-инвентаре или эндер-сундуке. Восстановление отменено.");return;}
            UUID newId=UUID.randomUUID();UUID actor=sender instanceof Player p?p.getUniqueId():null;
            storage.recover(oldId,newId,target.getUniqueId(),target.getName(),actor).whenComplete((recovered,recoverError)->sync(()->{
                if(recoverError!=null){sender.sendMessage("Восстановление не выполнено: "+recoverError.getMessage());return;}
                ItemStack replacement=items.createBlade(newId,recovered.kills());var leftovers=target.getInventory().addItem(replacement);leftovers.values().forEach(item->target.getWorld().dropItemNaturally(target.getLocation(),item));
                sender.sendMessage("Клинок восстановлен для "+target.getName()+": "+oldId+" -> "+newId+", убийств: "+recovered.kills());
                target.sendMessage(Component.text("Ваш Клинок душ восстановлен. Прогресс: "+recovered.kills(),NamedTextColor.LIGHT_PURPLE));
            }));
        }));return true;
    }
    private boolean isBladeOnline(UUID bladeId){
        for(Player player:Bukkit.getOnlinePlayers()){
            for(ItemStack item:player.getInventory().getContents())if(items.bladeId(item).filter(bladeId::equals).isPresent())return true;
            for(ItemStack item:player.getEnderChest().getContents())if(items.bladeId(item).filter(bladeId::equals).isPresent())return true;
        }return false;
    }
    private boolean denied(CommandSender s){s.sendMessage(Component.text("Недостаточно прав.",NamedTextColor.RED));return true;}
    private void sync(Runnable r){Bukkit.getScheduler().runTask(plugin,r);}
    @Override public List<String> onTabComplete(CommandSender s,Command c,String l,String[] a){if(a.length==1)return List.of("info","history","recipe","performance","diagnose","admin");if(a.length==2&&a[0].equalsIgnoreCase("admin"))return List.of("give","givemax","recover","setkills","setlevel","inspect","validate","stats","reload");if(a.length==3&&a[0].equalsIgnoreCase("admin")&&(a[1].equalsIgnoreCase("give")||a[1].equalsIgnoreCase("givemax")||a[1].equalsIgnoreCase("recover")))return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();return List.of();}
}
