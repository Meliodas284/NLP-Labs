from pathlib import Path

from transformers import GPT2LMHeadModel, GPT2Tokenizer

MODEL_NAME = "ai-forever/rugpt3large_based_on_gpt2"

PROMPT = (
    "У орнитолога на столе сидел попугай, а рядом лежал бинокль. "
    "У астронома на столе лежала звёздная карта, а рядом стоял телескоп. "
    "У биолога на столе сидела зелёная"
)

TARGET_WORDS = ["лягушка", "микроскоп"]

RESULT_PATH = Path(__file__).parent / "result.txt"


def load_tokenizer_and_model(model_name_or_path):
    return GPT2Tokenizer.from_pretrained(
        model_name_or_path
    ), GPT2LMHeadModel.from_pretrained(model_name_or_path)


def main() -> None:
    tokenizer, model = load_tokenizer_and_model(MODEL_NAME)

    input_ids = tokenizer.encode(PROMPT, return_tensors="pt")

    out = model.generate(
        input_ids,
        max_length=80,
        do_sample=False,
        num_beams=5,
        repetition_penalty=1.0,
        no_repeat_ngram_size=0,
    )

    text = tokenizer.decode(out[0])

    lines = [
        "Слова: " + ", ".join(TARGET_WORDS),
        "",
        "Промпт:",
        PROMPT,
        "",
        "Результат:",
        text,
    ]

    report = "\n".join(lines)

    print(report)
    RESULT_PATH.write_text(report + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
