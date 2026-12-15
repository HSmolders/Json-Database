package client;

import com.beust.jcommander.JCommander;
import com.beust.jcommander.Parameter;

public class CommandLineArguments {

    @Parameter(names = "-t", description = "Request type")
    private String type;

    @Parameter(names = "-k", description = "Database key")
    private String key;

    @Parameter(names = "-v", description = "Record value")
    private String value;

    @Parameter(names = "-in", description = "JSON input file")
    private String fileName;

    private CommandLineArguments() {}

    public static CommandLineArguments parse(String[] args) {

        CommandLineArguments cla = new CommandLineArguments();
        JCommander.newBuilder()
                .addObject(cla)
                .build()
                .parse(args);

        cla.validate();

        return cla;
    }

    private void validate() throws InvalidArgumentException {
        if (fileName != null) {
            if (type != null || key != null || value != null) {
                throw new InvalidArgumentException(
                        "[-in] cannot be combined with other arguments");
            }
        } else if (type == null) {
            throw new InvalidArgumentException(
                    "[-t] is required when not using [-in]");
        }
    }

    public String getType() {
        return type;
    }

    public String getKey() {
        return key;
    }

    public String getValue() {
        return value;
    }

    public String getFileName() {
        return fileName;
    }

    public boolean isFile() {
        return fileName != null;
    }
}
