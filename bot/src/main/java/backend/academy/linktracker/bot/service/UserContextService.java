package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.model.UserState;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class UserContextService {
  private final Map<Long, UserState> states = new ConcurrentHashMap<>();
  private final Map<Long, String> tempLinks = new ConcurrentHashMap<>();

  public void setState(Long chatId, UserState state) {
    states.put(chatId, state);
  }

  public UserState getState(Long chatId) {
    return states.getOrDefault(chatId, UserState.DEFAULT);
  }

  public void setTempLink(Long chatId, String link) {
    tempLinks.put(chatId, link);
  }

  public String getTempLink(Long chatId) {
    return tempLinks.get(chatId);
  }

  public void reset(Long chatId) {
    states.remove(chatId);
    tempLinks.remove(chatId);
  }
}
