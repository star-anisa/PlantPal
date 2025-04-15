import sys
import os
from PIL import Image

def calculate_health_index(image_path):
    try:
        with Image.open(image_path) as img:
            img = img.convert('RGB')
            width, height = img.size
            total_pixels = width * height
            
            if total_pixels == 0:
                return 0.0
            
            sum_red = 0
            sum_green = 0
            sum_blue = 0
            
            pixels = list(img.getdata())
            
            for r, g, b in pixels:
                sum_red += r
                sum_green += g
                sum_blue += b
            
            avg_red = sum_red / total_pixels
            avg_green = sum_green / total_pixels
            avg_blue = sum_blue / total_pixels
            
            denominator = avg_green + avg_red - avg_blue
            if denominator == 0:
                return 0.0
            
            return (avg_green - avg_red) / denominator
            
    except Exception as e:
        print(f"Error processing {image_path}: {str(e)}")
        return None
def classify_image(hi):
    if hi > HEALTHY_THRESHOLD:
        return "healthy"
    elif hi < UNHEALTHY_THRESHOLD:
        return "unhealthy"
    return "stressed"

def process_directory(directory, true_label):
    results = {"healthy": 0, "unhealthy": 0, "stressed": 0}
    for filename in os.listdir(directory):
        filepath = os.path.join(directory, filename)
        if os.path.isfile(filepath):
            hi = calculate_health_index(filepath)
            if hi is not None:
                classification = classify_image(hi)
                results[classification] += 1
                print(f"{filename}: {hi:.4f} → {classification}")
    return results

def calculate_accuracy(results, true_label):
    total = results["healthy"] + results["unhealthy"] + results["stressed"]
    if total == 0:
        return 0.0
    
    # Exclude stressed images from calculation
    valid_cases = total - results["stressed"]
    if valid_cases == 0:
        return 0.0
        
    correct = results[true_label]
    return (correct / valid_cases) * 100

if __name__ == "__main__":
    if len(sys.argv) != 3:
        print("Usage: python health_index.py <healthy_dir> <unhealthy_dir>")
        sys.exit(1)

    healthy_dir, unhealthy_dir = sys.argv[1:3]

    # Process directories
    healthy_results = process_directory(healthy_dir, "healthy")
    unhealthy_results = process_directory(unhealthy_dir, "unhealthy")

    # Calculate accuracies
    healthy_accuracy = calculate_accuracy(healthy_results, "healthy")
    unhealthy_accuracy = calculate_accuracy(unhealthy_results, "unhealthy")

    print("\nClassification Results (stressed images ignored):")
    print(f"Healthy Accuracy: {healthy_accuracy:.2f}%")
    print(f"Unhealthy Accuracy: {unhealthy_accuracy:.2f}%")
    print("\nThresholds:")
    print(f"Healthy: >{HEALTHY_THRESHOLD:.4f}, Unhealthy: <{UNHEALTHY_THRESHOLD:.4f}")
    print(f"Stressed Range: {STRESSED_RANGE[0]:.4f}-{STRESSED_RANGE[1]:.4f}")