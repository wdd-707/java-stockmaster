JAVAC   = javac
JAVA    = java
SRC_DIR = src
OUT_DIR = out

.PHONY: all run run-swing run-fork clean

all: $(OUT_DIR)
	find $(SRC_DIR) -name "*.java" > sources.txt
	$(JAVAC) -encoding UTF-8 -d $(OUT_DIR) @sources.txt
	@rm -f sources.txt

run: all
	$(JAVA) -cp $(OUT_DIR) app.Main

run-swing: all
	$(JAVA) -cp $(OUT_DIR) app.MainSwing

run-fork: all
	$(JAVA) -cp $(OUT_DIR) app.MainSwingFork

clean:
	rm -rf $(OUT_DIR) sources.txt

$(OUT_DIR):
	mkdir -p $(OUT_DIR)
