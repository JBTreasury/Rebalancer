package com.rebalancer.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.apache.avro.Schema;
import org.apache.avro.SchemaCompatibility;
import org.apache.avro.SchemaCompatibility.SchemaCompatibilityType;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Checks that today's code can still read messages written with the schemas on the target branch.
 * CI copies those schemas into a folder and passes its path. See ci.yml.
 */
@EnabledIfSystemProperty(named = "avro.previous", matches = ".+")
class AvroBackwardCompatibilityTest {

	@ParameterizedTest
	@MethodSource("previousSchemas")
	void currentSchemaReadsMessagesWrittenWithThePreviousOne(Path previousFile) throws Exception {
		Path currentFile = Path.of("src/main/avro").resolve(previousFile.getFileName());
		assertThat(currentFile).as("A schema in use must not be deleted").exists();

		Schema current = new Schema.Parser().parse(Files.readString(currentFile));
		Schema previous = new Schema.Parser().parse(Files.readString(previousFile));

		var result = SchemaCompatibility.checkReaderWriterCompatibility(current, previous);
		assertThat(result.getType()).as(result.getDescription()).isEqualTo(SchemaCompatibilityType.COMPATIBLE);
	}

	static List<Path> previousSchemas() throws Exception {
		try (Stream<Path> files = Files.list(Path.of(System.getProperty("avro.previous")))) {
			return files.filter(file -> file.toString().endsWith(".avsc")).toList();
		}
	}

}
