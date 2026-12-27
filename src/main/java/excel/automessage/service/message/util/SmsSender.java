package excel.automessage.service.message.util;

import excel.automessage.dto.message.MessageDTO;
import excel.automessage.dto.message.MessageResponseDTO;

public interface SmsSender {

    MessageResponseDTO send(MessageDTO message);

}
