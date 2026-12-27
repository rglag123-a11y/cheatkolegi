package healthindicators.utils;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class AiChatHistoryStore {
   private final List<AiChatHistoryStore.AiChatSession> entries = new ArrayList<>();

   public final synchronized List<AiChatHistoryStore.AiChatSession> entries() {
      return List.copyOf(this.entries);
   }

   public final synchronized void save(AiChatHistoryStore.AiChatSession var1) {
      if (!var1.messages().isEmpty()) {
         if (var1.messages().size() <= 160 && var1.messages().stream().mapToInt(String::length).sum() <= 32000) {
            this.entries.removeIf(var1x -> var1x.id().equals(var1.id()));
            this.entries.addFirst(var1);

            while (this.entries.size() > 30) {
               this.entries.removeLast();
            }
         } else {
            throw new IllegalArgumentException("History limit exceeded");
         }
      }
   }

   public final synchronized void clear() {
      this.entries.clear();
   }

   @Environment(EnvType.CLIENT)
   public record AiChatSession(String id, long updated, String title, String model, String style, String effort, List<String> messages) {
      public AiChatSession(String id, long updated, String title, String model, String style, String effort, List<String> messages) {
         messages = List.copyOf(messages);
         this.id = id;
         this.updated = updated;
         this.title = title;
         this.model = model;
         this.style = style;
         this.effort = effort;
         this.messages = messages;
      }
   }
}
