from pathlib import Path

import torch
from transformers import (
    AutoModelForCausalLM,
    AutoTokenizer,
    LogitsProcessor,
    LogitsProcessorList,
)

MODEL_NAME = "ai-forever/rugpt3large_based_on_gpt2"

PROMPTS = [
    "Утром студент проснулся и решил",
    "Хороший студент каждый день должен",
    "Студент обещал маме, что будет",
    "Отличник всё свободное время посвящает",
    "Студент не выходил из комнаты три дня, потому что ему нужно было",
    "Первокурсники с нетерпением ждут",
    "Декан лично пригласил студентов на",
    "Расписание на понедельник: первая пара —",
]

BANNED_WORDS = [
    "пара", "пары", "паре", "пару", "парах", "пар",
    "лекция", "лекции", "лекцию", "лекций", "лекциях",
    "экзамен", "экзамена", "экзамену", "экзамене", "экзамены", "экзаменов", "экзаменам",
    "зачёт", "зачёта", "зачёту", "зачет", "зачета", "зачету",
    "сессия", "сессии", "сессию",
    "учёба", "учёбы", "учёбе", "учёбу", "учеба", "учебы", "учебе", "учебу",
    "учиться", "учился", "занятие", "занятия", "занятий", "занятиям", "занятиях",
    "уроки", "уроков", "университет", "университета", "университете",
    "институт", "института", "институте", "диплом", "диплома", "дипломом",
    "курсовую", "знания", "работу", "работать",
]

FAVORITE_WORDS = [
    "играть", "игры", "компьютерные", "футболу",
    "спать", "поспать", "выспаться", "диван", "диване",
    "сериал", "сериала", "сериалы", "сериалов",
    "вечеринка", "вечеринки", "вечеринке", "вечеринку", "танцы", "танцевать",
    "дискотека", "дискотеку", "дискотеке", "каникулы", "каникул", "каникулам",
]

PENALTY = -20.0
BOOST = 5.0

RESULT_PATH = Path(__file__).parent / "result.txt"


class LazyStudentLogitsProcessor(LogitsProcessor):

    def __init__(self, tokenizer, banned_words, favorite_words):
        self.banned = self.encode_words(tokenizer, banned_words)
        self.favorite = self.encode_words(tokenizer, favorite_words)

    def encode_words(self, tokenizer, words):
        sequences = []
        for word in words:
            for variant in (word, " " + word, word.capitalize(), " " + word.capitalize()):
                sequences.append(tokenizer.encode(variant, add_special_tokens=False))
        return sequences

    def is_written(self, generated, tokens):
        n = len(tokens)
        return any(generated[i:i + n] == tokens for i in range(len(generated) - n + 1))

    def change_scores(self, generated, scores, sequences, value):
        changes = {}
        for tokens in sequences:
            for i in range(len(tokens)):
                if i == 0 or generated[-i:] == tokens[:i]:
                    share = (i + 1) / len(tokens)
                    changes[tokens[i]] = max(share, changes.get(tokens[i], 0))
        for token_id, share in changes.items():
            scores[token_id] += value * share

    def __call__(self, input_ids: torch.LongTensor, scores: torch.FloatTensor) -> torch.FloatTensor:
        for row in range(input_ids.shape[0]):
            generated = input_ids[row].tolist()
            self.change_scores(generated, scores[row], self.banned, PENALTY)
            favorite = [tokens for tokens in self.favorite if not self.is_written(generated, tokens)]
            self.change_scores(generated, scores[row], favorite, BOOST)
        return scores


def generate(model, tokenizer, prompt, logits_processor=None):
    inputs = tokenizer(prompt, return_tensors="pt")
    outputs = model.generate(
        **inputs,
        max_new_tokens=50,
        do_sample=False,
        stop_strings=[".", "!", "?"],
        tokenizer=tokenizer,
        logits_processor=logits_processor,
        pad_token_id=tokenizer.eos_token_id,
    )
    return tokenizer.decode(outputs[0], skip_special_tokens=True)


def main() -> None:
    tokenizer = AutoTokenizer.from_pretrained(MODEL_NAME)
    model = AutoModelForCausalLM.from_pretrained(MODEL_NAME)

    processor = LazyStudentLogitsProcessor(tokenizer, BANNED_WORDS, FAVORITE_WORDS)
    logits_processor = LogitsProcessorList([processor])

    lines = [
        "Подавляем: " + ", ".join(BANNED_WORDS),
        "Подсвечиваем: " + ", ".join(FAVORITE_WORDS),
    ]
    for prompt in PROMPTS:
        lines += [
            "",
            "Промпт: " + prompt,
            "",
            "Без обработчика:",
            generate(model, tokenizer, prompt),
            "",
            "С обработчиком:",
            generate(model, tokenizer, prompt, logits_processor),
            "",
            "-" * 60,
        ]

    report = "\n".join(lines)
    print(report)
    RESULT_PATH.write_text(report + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
