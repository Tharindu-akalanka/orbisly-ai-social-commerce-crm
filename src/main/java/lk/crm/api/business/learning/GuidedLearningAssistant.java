package lk.crm.api.business.learning;

import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "crm.ai.provider", havingValue = "guided", matchIfMissing = true)
public class GuidedLearningAssistant implements LearningAssistant {
    private static final String[] CATEGORIES = {
        "GENERAL", "PRODUCTS", "REPLY_STYLE", "DELIVERY", "PAYMENT", "RETURNS", "ORDER_POLICY"
    };
    private static final String[] TITLES = {
        "Business overview",
        "Products and customers",
        "Reply style examples",
        "Delivery policy",
        "Payment instructions",
        "Returns policy",
        "Special instructions"
    };
    private static final String[] EN = {
        "What products do you sell, and who usually buys them?",
        "Paste 2-3 replies you have sent to customers so I can learn your friendly or professional style. Remove customer names, phone numbers, and addresses first.",
        "Where do you deliver, what does delivery cost, and how long does it take?",
        "How should customers pay? Please describe your approved payment instructions, without passwords or API keys.",
        "What is your return or exchange policy?",
        "What else should I know, and when should I ask you to help a customer?",
        "Thank you. Review the suggested business memories below and save the ones you want me to remember. You can also tell me more."
    };
    private static final String[] SI = {
        "ඔබ විකුණන භාණ්ඩ මොනවාද? සාමාන්‍යයෙන් ඒවා මිලදී ගන්නේ කවුද?",
        "ඔබ පාරිභෝගිකයන්ට යවපු replies 2-3ක් එවන්න. ඒවායෙන් ඔබේ friendly හෝ professional කතා රටාව ඉගෙනගන්න පුළුවන්. මුලින් නම්, දුරකථන අංක සහ ලිපින ඉවත් කරන්න.",
        "භාණ්ඩ යවන්නේ කුමන ප්‍රදේශවලටද? බෙදාහැරීමේ ගාස්තුව සහ ගතවන කාලය කොපමණද?",
        "පාරිභෝගිකයන් මුදල් ගෙවන්නේ කොහොමද? මුරපද හෝ API keys නොදා, ගෙවීමේ උපදෙස් කියන්න.",
        "භාණ්ඩ ආපසු භාරගැනීමේ හෝ මාරු කිරීමේ ප්‍රතිපත්තිය මොකක්ද?",
        "මම තව දැනගත යුතු දේවල් මොනවාද? පාරිභෝගිකයෙකුට උදව් කිරීමට ඔබට යොමු කළ යුත්තේ කවදාද?",
        "ස්තුතියි. පහත යෝජිත ව්‍යාපාර තොරතුරු බලලා මතක තබාගත යුතු දේවල් save කරන්න. තවත් විස්තරත් කියන්න පුළුවන්."
    };

    public String mode() {
        return "GUIDED";
    }

    public boolean ready() {
        return true;
    }

    public Reply respond(String language, List<Turn> history, List<Fact> savedFacts) {
        int index = (int) history.stream()
                        .filter(turn -> "user".equals(turn.role()))
                        .count()
                - 1;
        int category = Math.min(Math.max(index, 0), CATEGORIES.length - 1);
        String answer = history.get(history.size() - 1).text();
        return new Reply(
                ("si".equals(language) ? SI : EN)[category],
                List.of(new Fact(CATEGORIES[category], TITLES[category], answer)),
                0,
                0);
    }
}
